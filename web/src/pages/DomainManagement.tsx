import React, { useCallback, useEffect, useState } from 'react';
import ReactFlow, {
  Background,
  BackgroundVariant,
  Connection,
  ConnectionMode,
  OnConnectStartParams,
  Controls,
  Edge,
  EdgeChange,
  EdgeRemoveChange,
  MarkerType,
  MiniMap,
  Node,
  NodeChange,
  NodePositionChange,
  applyNodeChanges,
  useEdgesState,
  useNodesState,
} from 'reactflow';
import 'reactflow/dist/style.css';
import { Button, Drawer, Form, Input, List, Modal, Popconfirm, Radio, Space, Tag, message } from 'antd';
import { PlusOutlined, SaveOutlined, TableOutlined } from '@ant-design/icons';
import { domainApi, tableApi } from '@/services';
import {
  DEFAULT_SOURCE_HANDLE_DIRECTION,
  DEFAULT_TARGET_HANDLE_DIRECTION,
  DOMAIN_HANDLE_DIRECTIONS,
  DOMAIN_HANDLE_IDS,
} from '@/types';
import type {
  Domain,
  DomainEdgeData,
  DomainHandleDirection,
  DomainHandleSelection,
  DomainNodeData,
  DomainRelation,
  DomainRelationDirection,
  TableInfo,
} from '@/types';

import DomainNode from '@/components/DomainNode';
import AddTableModal from '@/components/AddTableModal';
import EditTableModal from '@/components/EditTableModal';

const nodeTypes = {
  domainNode: DomainNode,
};

const DOMAIN_HANDLE_ID_PATTERN = /^(?:source|target)-(top|right|bottom|left)$/;

const isDomainHandleDirection = (value: string): value is DomainHandleDirection => {
  return (DOMAIN_HANDLE_DIRECTIONS as readonly string[]).includes(value);
};

const parseDomainHandleDirection = (
  handleValue: string | null | undefined,
  handleType: 'source' | 'target'
): DomainHandleDirection => {
  const fallbackDirection = handleType === 'source' ? DEFAULT_SOURCE_HANDLE_DIRECTION : DEFAULT_TARGET_HANDLE_DIRECTION;

  if (!handleValue) {
    return fallbackDirection;
  }

  if (isDomainHandleDirection(handleValue)) {
    return handleValue;
  }

  const match = handleValue.match(DOMAIN_HANDLE_ID_PATTERN);

  if (match) {
    return match[1] as DomainHandleDirection;
  }

  return fallbackDirection;
};

const buildRelationKey = (
  sourceNodeId: string,
  sourceDirection: DomainHandleDirection,
  targetNodeId: string,
  targetDirection: DomainHandleDirection
): string => {
  return `${sourceNodeId}:${sourceDirection}->${targetNodeId}:${targetDirection}`;
};

type NodePositionChangeWithPosition = NodePositionChange & {
  position: {
    x: number;
    y: number;
  };
};

const isNodePositionChange = (change: NodeChange): change is NodePositionChangeWithPosition => {
  return change.type === 'position' && change.position !== undefined;
};

const DomainManagement: React.FC = () => {
  const [nodes, setNodes] = useNodesState<DomainNodeData>([]);
  const [edges, setEdges, onEdgesChange] = useEdgesState<DomainEdgeData>([]);
  const [, setDomains] = useState<Domain[]>([]);
  const [selectedDomain, setSelectedDomain] = useState<Domain | null>(null);
  const [isModalVisible, setIsModalVisible] = useState(false);
  const [isDrawerVisible, setIsDrawerVisible] = useState(false);
  const [isAddTableModalVisible, setIsAddTableModalVisible] = useState(false);
  const [isEditTableModalVisible, setIsEditTableModalVisible] = useState(false);
  const [selectedTable, setSelectedTable] = useState<TableInfo | null>(null);
  const [tables, setTables] = useState<TableInfo[]>([]);
  const [pendingSourceSelection, setPendingSourceSelection] = useState<DomainHandleSelection | null>(null);
  const [pendingTargetSelection, setPendingTargetSelection] = useState<DomainHandleSelection | null>(null);
  const [isDirectionModalVisible, setIsDirectionModalVisible] = useState(false);
  const [pendingRelationDirection, setPendingRelationDirection] = useState<DomainRelationDirection>('forward');
  const [isCreatingRelation, setIsCreatingRelation] = useState(false);
  const [connectingSourceSelection, setConnectingSourceSelection] = useState<DomainHandleSelection | null>(null);
  const [form] = Form.useForm();

  const resetPendingConnection = useCallback(() => {
    setPendingSourceSelection(null);
    setPendingTargetSelection(null);
    setPendingRelationDirection('forward');
  }, []);

  // 加载域下的表
  const loadTables = useCallback(async (domainId: number) => {
    try {
      const data = await tableApi.listByDomain(domainId);
      setTables(data);
    } catch (error: any) {
      message.error(error.message || '加载表列表失败');
    }
  }, []);

  // 删除域
  const handleDeleteDomain = useCallback(async (id: number) => {
    try {
      await domainApi.delete(id);
      message.success('删除成功');
      const updatedDomains = await domainApi.list();
      setDomains(updatedDomains);
      setNodes((currentNodes) =>
        currentNodes
          .filter((node) => node.id !== String(id))
          .map((node) => ({
            ...node,
            data: {
              ...node.data,
              domain: updatedDomains.find((domain) => String(domain.id) === node.id) ?? node.data.domain,
            },
          }))
      );
      loadRelations();
    } catch (error: any) {
      message.error(error.message || '删除失败');
    }
  }, [setNodes]);

  const handleDomainHandleClick = useCallback((selection: DomainHandleSelection) => {
    if (isDirectionModalVisible || pendingTargetSelection) {
      setIsDirectionModalVisible(false);
      setPendingSourceSelection(selection);
      setPendingTargetSelection(null);
      setPendingRelationDirection('forward');
      return;
    }

    if (!pendingSourceSelection) {
      setPendingSourceSelection(selection);
      setPendingTargetSelection(null);
      return;
    }

    const isSameHandle =
      pendingSourceSelection.nodeId === selection.nodeId &&
      pendingSourceSelection.direction === selection.direction;

    if (isSameHandle) {
      resetPendingConnection();
      return;
    }

    if (pendingSourceSelection.nodeId === selection.nodeId) {
      message.warning('起点和终点不能是同一个域');
      return;
    }

    setPendingTargetSelection(selection);
    setPendingRelationDirection('forward');
    setIsDirectionModalVisible(true);
  }, [isDirectionModalVisible, pendingSourceSelection, pendingTargetSelection, resetPendingConnection]);

  const decorateNodeData = useCallback((node: Node<DomainNodeData>): Node<DomainNodeData> => {
    return {
      ...node,
      data: {
        ...node.data,
        onDelete: handleDeleteDomain,
        onHandleClick: handleDomainHandleClick,
        activeSourceHandle: pendingSourceSelection?.nodeId === node.id ? pendingSourceSelection.direction : undefined,
        activeTargetHandle: pendingTargetSelection?.nodeId === node.id ? pendingTargetSelection.direction : undefined,
        connectingSourceNodeId: connectingSourceSelection?.nodeId,
        connectingSourceHandle: connectingSourceSelection?.nodeId === node.id
          ? connectingSourceSelection.direction
          : undefined,
        isConnectableTarget: Boolean(connectingSourceSelection && connectingSourceSelection.nodeId !== node.id),
      },
    };
  }, [connectingSourceSelection, handleDeleteDomain, handleDomainHandleClick, pendingSourceSelection, pendingTargetSelection]);

  // 加载域关系（连线）
  const loadRelations = useCallback(async () => {
    try {
      const relations = await domainApi.getRelations();
      const pendingRelations = new Map<string, {
        relation: DomainRelation;
        sourceNodeId: string;
        targetNodeId: string;
        sourceDirection: DomainHandleDirection;
        targetDirection: DomainHandleDirection;
      }>();
      const flowEdges: Edge<DomainEdgeData>[] = [];

      relations.forEach((relation, index) => {
        const sourceDirection = parseDomainHandleDirection(relation.sourceHandle, 'source');
        const targetDirection = parseDomainHandleDirection(relation.targetHandle, 'target');
        const sourceNodeId = String(relation.sourceDomainId);
        const targetNodeId = String(relation.targetDomainId);
        const reverseKey = buildRelationKey(targetNodeId, targetDirection, sourceNodeId, sourceDirection);
        const matchedReverseRelation = pendingRelations.get(reverseKey);

        if (matchedReverseRelation) {
          pendingRelations.delete(reverseKey);

          const relationIds = [matchedReverseRelation.relation.id, relation.id].filter(
            (id): id is number => id != null
          );
          const sortedRelationIds = [...relationIds].sort((left, right) => left - right);

          flowEdges.push({
            id: sortedRelationIds.length > 0
              ? `bidirectional-${sortedRelationIds.join('-')}`
              : `bidirectional-${matchedReverseRelation.sourceNodeId}-${matchedReverseRelation.targetNodeId}-${index}`,
            source: matchedReverseRelation.sourceNodeId,
            target: matchedReverseRelation.targetNodeId,
            sourceHandle: DOMAIN_HANDLE_IDS[matchedReverseRelation.sourceDirection],
            targetHandle: DOMAIN_HANDLE_IDS[matchedReverseRelation.targetDirection],
            markerStart: { type: MarkerType.ArrowClosed },
            markerEnd: { type: MarkerType.ArrowClosed },
            animated: true,
            type: 'smoothstep',
            data: {
              relationDirection: 'bidirectional',
              relationIds,
            },
          });

          return;
        }

        const relationKey = buildRelationKey(sourceNodeId, sourceDirection, targetNodeId, targetDirection);

        pendingRelations.set(relationKey, {
          relation,
          sourceNodeId,
          targetNodeId,
          sourceDirection,
          targetDirection,
        });
      });

      pendingRelations.forEach(({ relation, sourceNodeId, targetNodeId, sourceDirection, targetDirection }, index) => {
        const relationIds = relation.id != null ? [relation.id] : [];

        flowEdges.push({
          id: relation.id != null
            ? String(relation.id)
            : `relation-${sourceNodeId}-${targetNodeId}-${index}`,
          source: sourceNodeId,
          target: targetNodeId,
          sourceHandle: DOMAIN_HANDLE_IDS[sourceDirection],
          targetHandle: DOMAIN_HANDLE_IDS[targetDirection],
          markerEnd: { type: MarkerType.ArrowClosed },
          type: 'smoothstep',
          data: {
            relationDirection: relation.relationDirection ?? 'forward',
            relationIds,
          },
        });
      });

      setEdges(flowEdges);
    } catch (error) {
      console.error('加载域关系失败:', error);
      setEdges([]);
    }
  }, [setEdges]);

  const buildRelationPayloads = useCallback((
    sourceSelection: DomainHandleSelection,
    targetSelection: DomainHandleSelection,
    relationDirection: DomainRelationDirection
  ): DomainRelation[] => {
    const forwardRelation: DomainRelation = {
      sourceDomainId: Number(sourceSelection.nodeId),
      targetDomainId: Number(targetSelection.nodeId),
      sourceHandle: sourceSelection.direction,
      targetHandle: targetSelection.direction,
      relationDirection: 'forward',
    };

    const reverseRelation: DomainRelation = {
      sourceDomainId: Number(targetSelection.nodeId),
      targetDomainId: Number(sourceSelection.nodeId),
      sourceHandle: targetSelection.direction,
      targetHandle: sourceSelection.direction,
      relationDirection: 'reverse',
    };

    if (relationDirection === 'forward') {
      return [forwardRelation];
    }

    if (relationDirection === 'reverse') {
      return [reverseRelation];
    }

    return [forwardRelation, reverseRelation];
  }, []);

  const createRelationBySelection = useCallback(async (
    sourceSelection: DomainHandleSelection,
    targetSelection: DomainHandleSelection,
    relationDirection: DomainRelationDirection
  ) => {
    const relationPayloads = buildRelationPayloads(sourceSelection, targetSelection, relationDirection);

    if (relationPayloads.some((relation) => Number.isNaN(relation.sourceDomainId) || Number.isNaN(relation.targetDomainId))) {
      message.error('连线信息无效，请重试');
      return;
    }

    setIsCreatingRelation(true);

    try {
      const results = await Promise.allSettled(
        relationPayloads.map((payload) => domainApi.createRelation(payload))
      );
      const successCount = results.filter((result) => result.status === 'fulfilled').length;

      if (successCount === relationPayloads.length) {
        message.success('关系已创建');
      } else if (successCount > 0) {
        message.warning('部分关系创建成功，已刷新画布');
      } else {
        message.error('创建关系失败');
      }

      await loadRelations();
    } finally {
      setIsCreatingRelation(false);
    }
  }, [buildRelationPayloads, loadRelations]);

  // 加载域列表
  const loadDomains = useCallback(async () => {
    try {
      const data = await domainApi.list();
      setDomains(data);

      const flowNodes: Node<DomainNodeData>[] = data.map((domain) => {
        const node: Node<DomainNodeData> = {
          id: String(domain.id),
          type: 'domainNode',
          position: {
            x: domain.positionX ?? 100,
            y: domain.positionY ?? 100,
          },
          data: { label: domain.name, domain },
        };

        return decorateNodeData(node);
      });

      setNodes(flowNodes);
    } catch (error: any) {
      message.error(error.message || '加载域列表失败');
    }
  }, [decorateNodeData, setNodes]);

  useEffect(() => {
    loadDomains();
    loadRelations();
  }, [loadDomains, loadRelations]);

  useEffect(() => {
    setNodes((currentNodes) => currentNodes.map(decorateNodeData));
  }, [decorateNodeData, setNodes]);

  // 支持拖拽连线作为兜底交互，统一弹出方向选择
  const onConnectStart = useCallback((_: React.MouseEvent | React.TouchEvent, params: OnConnectStartParams) => {
    const sourceNodeId = params.nodeId;

    if (!sourceNodeId) {
      setConnectingSourceSelection(null);
      return;
    }

    const sourceDirection = parseDomainHandleDirection(params.handleId, 'source');
    setConnectingSourceSelection({ nodeId: sourceNodeId, direction: sourceDirection });
  }, []);

  const onConnect = useCallback((params: Connection) => {
    if (!params.source || !params.target) {
      return;
    }

    if (params.source === params.target) {
      message.warning('起点和终点不能是同一个域');
      return;
    }

    const sourceDirection = parseDomainHandleDirection(params.sourceHandle, 'source');
    const targetDirection = parseDomainHandleDirection(params.targetHandle, 'target');

    setPendingSourceSelection({ nodeId: params.source, direction: sourceDirection });
    setPendingTargetSelection({ nodeId: params.target, direction: targetDirection });
    setPendingRelationDirection('forward');
    setIsDirectionModalVisible(true);
  }, []);

  const onConnectEnd = useCallback(() => {
    setConnectingSourceSelection(null);
  }, []);

  // 节点变化时保存位置
  const onNodesChange = useCallback(
    (changes: NodeChange[]) => {
      setNodes((currentNodes) => applyNodeChanges(changes, currentNodes));

      const positionChanges = changes
        .filter(isNodePositionChange)
        .filter((change) => !change.dragging)
        .map((change) => ({
          id: change.id,
          positionX: Math.round(change.position.x),
          positionY: Math.round(change.position.y),
        }));

      if (positionChanges.length > 0) {
        domainApi.saveLayout({
          nodes: positionChanges,
          edges: [],
        }).catch((error) => {
          console.error('保存节点位置失败:', error);
        });
      }
    },
    [setNodes]
  );

  // 处理连线变化（包含删除关系）
  const handleEdgesChange = useCallback((changes: EdgeChange[]) => {
    const removedEdges = changes
      .filter((change): change is EdgeRemoveChange => change.type === 'remove')
      .map((change) => edges.find((edge) => edge.id === change.id))
      .filter((edge): edge is Edge<DomainEdgeData> => Boolean(edge));

    onEdgesChange(changes);

    const relationIds = Array.from(new Set(
      removedEdges.flatMap((edge) => {
        if (edge.data?.relationIds?.length) {
          return edge.data.relationIds;
        }

        if (/^\d+$/.test(edge.id)) {
          return [Number(edge.id)];
        }

        return [];
      })
    ));

    if (relationIds.length === 0) {
      return;
    }

    Promise.allSettled(relationIds.map((relationId) => domainApi.deleteRelation(relationId))).then((results) => {
      const successCount = results.filter((result) => result.status === 'fulfilled').length;

      if (successCount === relationIds.length) {
        message.success('关系已删除');
      } else if (successCount > 0) {
        message.warning('部分关系删除成功，已刷新画布');
      } else {
        message.error('删除关系失败');
      }

      loadRelations();
    });
  }, [edges, loadRelations, onEdgesChange]);

  // 保存画布布局
  const handleSaveLayout = useCallback(() => {
    const layoutData = {
      nodes: nodes.map((node) => ({
        id: node.id,
        positionX: node.position.x,
        positionY: node.position.y,
      })),
      edges: edges.map((edge) => ({
        id: edge.id,
        source: edge.source,
        target: edge.target,
      })),
    };

    domainApi.saveLayout(layoutData).then(() => {
      message.success('布局已保存');
    });
  }, [edges, nodes]);

  // 创建域
  const handleCreateDomain = async () => {
    try {
      const values = await form.validateFields();
      await domainApi.create(values);
      message.success('创建成功');
      setIsModalVisible(false);
      form.resetFields();
      loadDomains();
    } catch (error: any) {
      message.error(error.message || '创建失败');
    }
  };

  // 点击域节点
  const handleNodeClick = useCallback((_: React.MouseEvent, node: Node<DomainNodeData>) => {
    setSelectedDomain(node.data.domain);
    setIsDrawerVisible(true);
    loadTables(node.data.domain.id!);
  }, [loadTables]);

  // 添加表成功回调
  const handleAddTableSuccess = () => {
    if (selectedDomain) {
      loadTables(selectedDomain.id!);
    }
  };

  // 编辑表
  const handleEditTable = (table: TableInfo) => {
    setSelectedTable(table);
    setIsEditTableModalVisible(true);
  };

  // 编辑表成功回调
  const handleEditTableSuccess = () => {
    if (selectedDomain) {
      loadTables(selectedDomain.id!);
    }
    setSelectedTable(null);
  };

  const getDomainLabel = useCallback((nodeId: string) => {
    return nodes.find((node) => node.id === nodeId)?.data.label ?? nodeId;
  }, [nodes]);

  const handleDirectionModalCancel = () => {
    setIsDirectionModalVisible(false);
    resetPendingConnection();
  };

  const handleDirectionModalConfirm = async () => {
    if (!pendingSourceSelection || !pendingTargetSelection) {
      message.warning('请选择起点和终点后再创建关系');
      return;
    }

    await createRelationBySelection(
      pendingSourceSelection,
      pendingTargetSelection,
      pendingRelationDirection
    );

    setIsDirectionModalVisible(false);
    resetPendingConnection();
  };

  return (
    <div>
      <div style={{ marginBottom: 16, display: 'flex', gap: 8 }}>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setIsModalVisible(true)}>
          新增域
        </Button>
        <Button icon={<SaveOutlined />} onClick={handleSaveLayout}>
          保存布局
        </Button>
      </div>

      <div style={{ height: 'calc(100vh - 250px)', border: '1px solid #d9d9d9', borderRadius: '8px' }}>
        <ReactFlow
          nodes={nodes}
          edges={edges}
          onNodesChange={onNodesChange}
          onEdgesChange={handleEdgesChange}
          onConnect={onConnect}
          onConnectStart={onConnectStart}
          onConnectEnd={onConnectEnd}
          onNodeClick={handleNodeClick}
          nodeTypes={nodeTypes}
          connectionMode={ConnectionMode.Loose}
          connectOnClick={false}
          fitView
        >
          <Controls />
          <MiniMap />
          <Background variant={BackgroundVariant.Dots} gap={12} size={1} />
        </ReactFlow>
      </div>

      <Modal
        title="选择关系方向"
        open={isDirectionModalVisible}
        onOk={handleDirectionModalConfirm}
        onCancel={handleDirectionModalCancel}
        confirmLoading={isCreatingRelation}
        destroyOnClose
      >
        <Space direction="vertical" size={12} style={{ width: '100%' }}>
          <Radio.Group
            value={pendingRelationDirection}
            onChange={(event) => setPendingRelationDirection(event.target.value as DomainRelationDirection)}
          >
            <Space direction="vertical">
              <Radio value="forward">源 → 目标（单向）</Radio>
              <Radio value="reverse">目标 → 源（反向）</Radio>
              <Radio value="bidirectional">双向（↔）</Radio>
            </Space>
          </Radio.Group>

          {pendingSourceSelection && pendingTargetSelection && (
            <div style={{ color: '#8c8c8c', fontSize: 12 }}>
              起点：{getDomainLabel(pendingSourceSelection.nodeId)}（{pendingSourceSelection.direction}）
              {'，'}终点：{getDomainLabel(pendingTargetSelection.nodeId)}（{pendingTargetSelection.direction}）
            </div>
          )}
        </Space>
      </Modal>

      {/* 创建域弹窗 */}
      <Modal
        title="新增域"
        open={isModalVisible}
        onOk={handleCreateDomain}
        onCancel={() => {
          setIsModalVisible(false);
          form.resetFields();
        }}
      >
        <Form form={form} layout="vertical">
          <Form.Item
            label="域名称"
            name="name"
            rules={[{ required: true, message: '请输入域名称' }]}
          >
            <Input placeholder="请输入域名称" />
          </Form.Item>
          <Form.Item label="域描述" name="description">
            <Input.TextArea placeholder="请输入域描述" rows={3} />
          </Form.Item>
        </Form>
      </Modal>

      {/* 表管理抽屉 */}
      <Drawer
        title={selectedDomain ? `${selectedDomain.name} - 表管理` : '表管理'}
        placement="right"
        width={480}
        open={isDrawerVisible}
        onClose={() => setIsDrawerVisible(false)}
        extra={
          <Button
            type="primary"
            icon={<PlusOutlined />}
            size="small"
            onClick={() => setIsAddTableModalVisible(true)}
          >
            添加表
          </Button>
        }
      >
        <List
          dataSource={tables}
          renderItem={(table) => (
            <List.Item
              actions={[
                <Button
                  type="link"
                  size="small"
                  onClick={() => handleEditTable(table)}
                >
                  编辑
                </Button>,
                <Popconfirm
                  title="确定删除该表吗？"
                  onConfirm={() => tableApi.delete(table.id!).then(() => loadTables(selectedDomain!.id!))}
                >
                  <Button type="link" danger size="small">
                    删除
                  </Button>
                </Popconfirm>,
              ]}
            >
              <List.Item.Meta
                avatar={<TableOutlined style={{ fontSize: 24, color: '#667eea' }} />}
                title={table.tableName}
                description={
                  <Space direction="vertical" size={0}>
                    {table.tableComment && <span>{table.tableComment}</span>}
                    <div>
                      {table.partitions?.map((partition) => (
                        <Tag key={partition} color="blue">
                          {partition}
                        </Tag>
                      ))}
                    </div>
                    <span style={{ fontSize: 12, color: '#999' }}>
                      {table.columns?.length || 0} 个字段
                    </span>
                  </Space>
                }
              />
            </List.Item>
          )}
        />
      </Drawer>

      {/* 添加表弹窗 */}
      {selectedDomain && (
        <AddTableModal
          visible={isAddTableModalVisible}
          domainId={selectedDomain.id!}
          domainName={selectedDomain.name}
          onClose={() => setIsAddTableModalVisible(false)}
          onSuccess={handleAddTableSuccess}
        />
      )}

      {/* 编辑表弹窗 */}
      {selectedDomain && selectedTable && (
        <EditTableModal
          visible={isEditTableModalVisible}
          table={selectedTable}
          domainId={selectedDomain.id!}
          onClose={() => {
            setIsEditTableModalVisible(false);
            setSelectedTable(null);
          }}
          onSuccess={handleEditTableSuccess}
        />
      )}
    </div>
  );
};

export default DomainManagement;
