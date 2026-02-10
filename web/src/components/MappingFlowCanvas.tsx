import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { ArrowRightOutlined, DeleteOutlined, PlusOutlined, SaveOutlined, TableOutlined } from '@ant-design/icons';
import { Button, Empty, Form, List, Modal, Select, Space, Statistic, message } from 'antd';
import { domainApi, tableApi } from '@/services';
import type { ColumnInfo, Domain, FieldMapping, TableInfo } from '@/types';

const { Option } = Select;

interface MappingFlowCanvasProps {
  domainId?: number;
  initialTables?: TableInfo[];
  initialMappings?: FieldMapping[];
  onChange?: (tables: TableInfo[], mappings: FieldMapping[]) => void;
  onSave?: (tables: TableInfo[], mappings: FieldMapping[]) => void;
  onNext?: () => void;
}

const MappingFlowCanvas: React.FC<MappingFlowCanvasProps> = ({
  initialTables = [],
  initialMappings = [],
  onChange,
  onSave,
  onNext,
}) => {
  const [domains, setDomains] = useState<Domain[]>([]);
  const [tables, setTables] = useState<TableInfo[]>(initialTables);
  const [mappings, setMappings] = useState<FieldMapping[]>(initialMappings);

  const [isAddModalVisible, setIsAddModalVisible] = useState(false);
  const [selectedDomainId, setSelectedDomainId] = useState<number | null>(null);
  const [availableTables, setAvailableTables] = useState<TableInfo[]>([]);
  const [selectedTableIds, setSelectedTableIds] = useState<number[]>([]);

  const [manualSourceTableId, setManualSourceTableId] = useState<number | null>(null);
  const [manualSourceFieldId, setManualSourceFieldId] = useState<number | null>(null);
  const [manualTargetTableId, setManualTargetTableId] = useState<number | null>(null);
  const [manualTargetFieldId, setManualTargetFieldId] = useState<number | null>(null);

  const [form] = Form.useForm();

  useEffect(() => {
    if (onChange) {
      onChange(tables, mappings);
    }
  }, [tables, mappings, onChange]);

  useEffect(() => {
    domainApi.list().then(setDomains).catch(() => {
      message.error('加载域列表失败');
    });
  }, []);

  useEffect(() => {
    setTables(initialTables);
  }, [initialTables]);

  useEffect(() => {
    setMappings(initialMappings);
  }, [initialMappings]);

  const findField = useCallback((tableId?: number | null, fieldId?: number | null): ColumnInfo | undefined => {
    if (!tableId || !fieldId) {
      return undefined;
    }
    return tables.find((table) => table.id === tableId)?.columns?.find((column) => column.id === fieldId);
  }, [tables]);

  const handleDeleteTable = useCallback((tableId: number) => {
    setMappings((prevMappings) => prevMappings.filter(
      (mapping) => mapping.sourceTableId !== tableId && mapping.targetTableId !== tableId,
    ));
    setTables((prevTables) => prevTables.filter((table) => table.id !== tableId));
    message.success('表已移除');
  }, []);

  const loadDomainTables = useCallback(async (domainId: number) => {
    try {
      const data = await tableApi.listByDomain(domainId);
      const existingIds = new Set(tables.map((table) => table.id));
      setAvailableTables(data.filter((table) => table.id && !existingIds.has(table.id)));
    } catch (error: any) {
      message.error(error.message || '加载表列表失败');
    }
  }, [tables]);

  const handleDomainChange = useCallback((domainId?: number) => {
    if (!domainId) {
      setSelectedDomainId(null);
      setAvailableTables([]);
      setSelectedTableIds([]);
      form.setFieldsValue({ tableIds: [] });
      return;
    }

    setSelectedDomainId(domainId);
    setSelectedTableIds([]);
    form.setFieldsValue({ tableIds: [] });
    loadDomainTables(domainId);
  }, [form, loadDomainTables]);

  const handleOpenAddModal = () => {
    setIsAddModalVisible(true);
    form.resetFields();
    setSelectedDomainId(null);
    setAvailableTables([]);
    setSelectedTableIds([]);
  };

  const handleCancelAddModal = () => {
    setIsAddModalVisible(false);
    form.resetFields();
    setSelectedDomainId(null);
    setAvailableTables([]);
    setSelectedTableIds([]);
  };

  const handleAddTable = async () => {
    const selectedTables = availableTables.filter((table) => table.id && selectedTableIds.includes(table.id));

    if (selectedTables.length === 0) {
      message.warning('请选择要添加的表');
      return;
    }

    setTables((prevTables) => [...prevTables, ...selectedTables]);
    message.success(`成功添加 ${selectedTables.length} 个表`);
    handleCancelAddModal();
  };

  const handleDeleteMapping = useCallback((mapping: FieldMapping) => {
    setMappings((prevMappings) => prevMappings.filter(
      (item) => !(item.sourceFieldId === mapping.sourceFieldId && item.targetFieldId === mapping.targetFieldId),
    ));
  }, []);

  const handleManualAddMapping = useCallback(() => {
    if (!manualSourceTableId || !manualSourceFieldId || !manualTargetTableId || !manualTargetFieldId) {
      message.warning('请先选择完整的源字段和目标字段');
      return;
    }

    if (manualSourceTableId === manualTargetTableId) {
      message.warning('不能映射同一张表内的字段');
      return;
    }

    const sourceField = findField(manualSourceTableId, manualSourceFieldId);
    const targetField = findField(manualTargetTableId, manualTargetFieldId);

    if (!sourceField || !targetField) {
      message.error('字段信息不存在，请重新选择');
      return;
    }

    const exists = mappings.some(
      (mapping) => mapping.sourceFieldId === manualSourceFieldId && mapping.targetFieldId === manualTargetFieldId,
    );

    if (exists) {
      message.warning('该映射关系已存在');
      return;
    }

    const newMapping: FieldMapping = {
      sourceTableId: manualSourceTableId,
      sourceFieldId: manualSourceFieldId,
      targetTableId: manualTargetTableId,
      targetFieldId: manualTargetFieldId,
      sourceFieldName: sourceField.columnName,
      targetFieldName: targetField.columnName,
      mappingType: 'KEY',
      sortOrder: mappings.length,
    };

    setMappings((prevMappings) => [...prevMappings, newMapping]);

    setManualSourceTableId(null);
    setManualSourceFieldId(null);
    setManualTargetTableId(null);
    setManualTargetFieldId(null);

    message.success('映射关系已添加');
  }, [
    findField,
    manualSourceFieldId,
    manualSourceTableId,
    manualTargetFieldId,
    manualTargetTableId,
    mappings,
  ]);

  const handleSave = useCallback(() => {
    if (tables.length < 2) {
      message.warning('至少需要添加两张表');
      return;
    }

    if (mappings.length === 0) {
      message.warning('请至少添加一个字段映射');
      return;
    }

    onSave?.(tables, mappings);
    message.success('配置已保存');
  }, [tables, mappings, onSave]);

  const handleNext = useCallback(() => {
    if (tables.length < 2) {
      message.warning('至少需要添加两张表');
      return;
    }

    if (mappings.length === 0) {
      message.warning('请至少添加一个字段映射');
      return;
    }

    onNext?.();
  }, [tables, mappings, onNext]);

  const stats = useMemo(() => ({
    tableCount: tables.length,
    mappingCount: mappings.length,
    keyCount: mappings.filter((mapping) => mapping.mappingType === 'KEY').length,
    valueCount: mappings.filter((mapping) => mapping.mappingType === 'VALUE').length,
  }), [tables, mappings]);

  return (
    <div style={{ height: 'calc(100vh - 150px)', display: 'flex', flexDirection: 'column' }}>
      <div style={{ marginBottom: 16, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Space size={16}>
          <Button type="primary" icon={<PlusOutlined />} onClick={handleOpenAddModal}>
            添加表
          </Button>
          <Button icon={<SaveOutlined />} onClick={handleSave}>
            保存配置
          </Button>
          <Space size={8} style={{ fontSize: 12, color: '#999' }}>
            <Statistic title="表数量" value={stats.tableCount} suffix="个表" prefix={<TableOutlined />} style={{ fontSize: 12 }} />
            <Statistic title="映射数量" value={stats.mappingCount} suffix="个映射" style={{ fontSize: 12 }} />
          </Space>
        </Space>
        <Button type="primary" onClick={handleNext}>
          下一步
        </Button>
      </div>

      <div style={{ flex: 1, border: '1px solid #d9d9d9', borderRadius: '8px', background: '#fafafa', padding: 12 }}>
        {tables.length === 0 ? (
          <Empty
            description={(
              <div>
                <p>还没有添加表，点击左上角的"添加表"按钮开始配置</p>
                <p style={{ fontSize: 12, color: '#999' }}>可以添加多张表进行字段映射核对</p>
              </div>
            )}
            style={{ marginTop: 100 }}
          />
        ) : (
          <List
            size="small"
            dataSource={tables}
            renderItem={(table) => {
              const domainName = domains.find((domain) => domain.id === table.domainId)?.name || '未分组域';
              return (
                <List.Item
                  key={table.id}
                  actions={[
                    <Button
                      key={`remove-${table.id}`}
                      type="text"
                      danger
                      size="small"
                      onClick={() => handleDeleteTable(table.id!)}
                    >
                      移除
                    </Button>,
                  ]}
                >
                  <List.Item.Meta
                    title={`${table.tableName}（${domainName}）`}
                    description={table.tableComment || '暂无表说明'}
                  />
                </List.Item>
              );
            }}
          />
        )}
      </div>

      {tables.length > 0 && (
        <div style={{ marginTop: 16, padding: 12, background: '#f5f5f5', borderRadius: 8 }}>
          <div style={{ marginBottom: 8, fontWeight: 500 }}>手动添加字段映射</div>
          <Space wrap>
            <span style={{ color: '#ff4d4f', marginRight: 4 }}>*</span>
            <Select
              placeholder="源表"
              style={{ width: 180 }}
              value={manualSourceTableId}
              onChange={(value) => {
                setManualSourceTableId(value);
                setManualSourceFieldId(null);
              }}
            >
              {tables.map((table) => (
                <Option key={table.id} value={table.id}>{table.tableName}</Option>
              ))}
            </Select>
            <Select
              placeholder="源字段"
              style={{ width: 180 }}
              value={manualSourceFieldId}
              onChange={setManualSourceFieldId}
              disabled={!manualSourceTableId}
            >
              {tables.find((table) => table.id === manualSourceTableId)?.columns?.map((column) => (
                <Option key={column.id} value={column.id}>{column.columnName}</Option>
              ))}
            </Select>

            <ArrowRightOutlined style={{ color: '#999' }} />

            <Select
              placeholder="目标表"
              style={{ width: 180 }}
              value={manualTargetTableId}
              onChange={(value) => {
                setManualTargetTableId(value);
                setManualTargetFieldId(null);
              }}
            >
              {tables.map((table) => (
                <Option key={table.id} value={table.id}>{table.tableName}</Option>
              ))}
            </Select>
            <Select
              placeholder="目标字段"
              style={{ width: 180 }}
              value={manualTargetFieldId}
              onChange={setManualTargetFieldId}
              disabled={!manualTargetTableId}
            >
              {tables.find((table) => table.id === manualTargetTableId)?.columns?.map((column) => (
                <Option key={column.id} value={column.id}>{column.columnName}</Option>
              ))}
            </Select>
            <Button type="primary" onClick={handleManualAddMapping}>添加映射</Button>
          </Space>

          {mappings.length > 0 && (
            <div style={{ marginTop: 16 }}>
              <h4>已建立的映射 ({mappings.length})</h4>
              <List
                size="small"
                dataSource={mappings}
                renderItem={(mapping, index) => {
                  const sourceTable = tables.find((table) => table.id === mapping.sourceTableId);
                  const targetTable = tables.find((table) => table.id === mapping.targetTableId);

                  return (
                    <List.Item
                      key={`${mapping.sourceFieldId}-${mapping.targetFieldId}-${index}`}
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        padding: '8px 12px',
                        margin: '4px 0',
                        background: '#fff',
                        borderRadius: 4,
                      }}
                    >
                      <Space size={8} style={{ flex: 1 }}>
                        <span style={{ fontSize: 12 }}>
                          <span style={{ color: '#1890ff' }}>{sourceTable?.tableName || '未知表'}</span>
                          <span>.</span>
                          <span style={{ color: '#1890ff' }}>{mapping.sourceFieldName}</span>
                        </span>
                        <ArrowRightOutlined style={{ color: '#999' }} />
                        <span style={{ fontSize: 12 }}>
                          <span style={{ color: '#52c41a' }}>{targetTable?.tableName || '未知表'}</span>
                          <span>.</span>
                          <span style={{ color: '#52c41a' }}>{mapping.targetFieldName}</span>
                        </span>
                      </Space>
                      <Select
                        value={mapping.mappingType}
                        onChange={(value) => {
                          setMappings((prevMappings) => prevMappings.map((item, itemIndex) => (
                            itemIndex === index
                              ? { ...item, mappingType: value as FieldMapping['mappingType'] }
                              : item
                          )));
                        }}
                        size="small"
                        style={{ width: 100 }}
                      >
                        <Option value="KEY">KEY</Option>
                        <Option value="VALUE">VALUE</Option>
                        <Option value="TIME">TIME</Option>
                        <Option value="DIMENSION">DIMENSION</Option>
                      </Select>
                      <Button
                        type="text"
                        danger
                        size="small"
                        icon={<DeleteOutlined />}
                        onClick={() => handleDeleteMapping(mapping)}
                      >
                        删除
                      </Button>
                    </List.Item>
                  );
                }}
              />
            </div>
          )}
        </div>
      )}

      <Modal
        title="添加表"
        open={isAddModalVisible}
        onCancel={handleCancelAddModal}
        onOk={handleAddTable}
        width={600}
      >
        <Form form={form} layout="vertical" requiredMark>
          <Form.Item
            label="选择域"
            name="domainId"
            rules={[{ required: true, message: '请选择域' }]}
          >
            <Select
              placeholder="请选择域"
              onChange={(value) => handleDomainChange(value)}
              allowClear
            >
              {domains.map((domain) => (
                <Option key={domain.id} value={domain.id}>
                  {domain.name}
                </Option>
              ))}
            </Select>
          </Form.Item>

          {selectedDomainId && (
            <Form.Item
              label="选择表"
              name="tableIds"
              rules={[{ required: true, message: '请选择表' }]}
            >
              <Select
                mode="multiple"
                placeholder="请选择表（可多选）"
                style={{ width: '100%' }}
                onChange={(values) => setSelectedTableIds(values as number[])}
              >
                {availableTables.map((table) => (
                  <Option key={table.id} value={table.id}>
                    {table.tableName}
                    {table.tableComment && ` - ${table.tableComment}`}
                  </Option>
                ))}
              </Select>
            </Form.Item>
          )}
        </Form>
      </Modal>
    </div>
  );
};

export default MappingFlowCanvas;
