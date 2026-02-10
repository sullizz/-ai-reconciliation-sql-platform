import React, { useState, useCallback, useRef, useMemo } from 'react';
import { Button, Select, Tag, Space, Tooltip } from 'antd';
import { DeleteOutlined, CloseCircleOutlined, ArrowRightOutlined, EyeOutlined, EyeInvisibleOutlined } from '@ant-design/icons';
import type { ColumnInfo, FieldMapping } from '@/types';

const { Option } = Select;

interface FieldMappingCanvasProps {
  sourceColumns: ColumnInfo[];
  targetColumns: ColumnInfo[];
  mappings: FieldMapping[];
  onMappingsChange: (mappings: FieldMapping[]) => void;
}

interface DraggedField {
  id: string;
  type: 'source' | 'target';
  column: ColumnInfo;
}

const FieldMappingCanvas: React.FC<FieldMappingCanvasProps> = ({
  sourceColumns,
  targetColumns,
  mappings,
  onMappingsChange,
}) => {
  const [draggedField, setDraggedField] = useState<DraggedField | null>(null);
  const [tempLine, setTempLine] = useState<{ startX: number; startY: number; endX: number; endY: number } | null>(null);
  const [hoveredField, setHoveredField] = useState<string | null>(null);
  const [showConnections, setShowConnections] = useState(true);
  const [showMappedOnly, setShowMappedOnly] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);

  // 获取元素位置
  const getElementPosition = useCallback((elementId: string) => {
    const element = document.getElementById(elementId);
    if (!element) return null;

    const container = containerRef.current;
    if (!container) return null;

    const containerRect = container.getBoundingClientRect();
    const elementRect = element.getBoundingClientRect();

    return {
      x: elementRect.left - containerRect.left + elementRect.width / 2,
      y: elementRect.top - containerRect.top + elementRect.height / 2,
    };
  }, []);

  // 处理字段拖拽开始
  const handleDragStart = useCallback((e: React.DragEvent, column: ColumnInfo, type: 'source' | 'target') => {
    e.dataTransfer.effectAllowed = 'link';
    setDraggedField({
      id: `${type}-${column.id}`,
      type,
      column,
    });
  }, []);

  // 处理拖拽结束
  const handleDragEnd = useCallback(() => {
    setDraggedField(null);
    setTempLine(null);
  }, []);

  // 处理字段拖拽经过
  const handleDragOver = useCallback((e: React.DragEvent) => {
    e.preventDefault();
    e.dataTransfer.dropEffect = 'link';

    if (!draggedField || !containerRef.current) return;

    const containerRect = containerRef.current.getBoundingClientRect();
    const endX = e.clientX - containerRect.left;
    const endY = e.clientY - containerRect.top;

    const startPos = getElementPosition(draggedField.id);
    if (startPos) {
      setTempLine({
        startX: startPos.x,
        startY: startPos.y,
        endX,
        endY,
      });
    }
  }, [draggedField, getElementPosition]);

  // 处理字段放置
  const handleDrop = useCallback((e: React.DragEvent, targetColumn: ColumnInfo, targetType: 'source' | 'target') => {
    e.preventDefault();
    e.stopPropagation();

    if (!draggedField) return;

    // 不允许同类型字段连接
    if (draggedField.type === targetType) {
      return;
    }

    const sourceField = draggedField.type === 'source' ? draggedField.column : targetColumn;
    const targetField = draggedField.type === 'target' ? draggedField.column : targetColumn;

    // 检查字段 ID 是否有效
    if (!sourceField.id || !targetField.id) {
      console.error('字段 ID 无效:', sourceField, targetField);
      return;
    }

    // 检查是否已存在映射
    const existingMapping = mappings.find(
      (m) => m.sourceFieldId === sourceField.id || m.targetFieldId === targetField.id
    );

    try {
      if (existingMapping) {
        // 更新现有映射
        const updatedMappings = mappings.map((m) =>
          m === existingMapping
            ? {
                ...m,
                sourceFieldId: sourceField.id!,
                targetFieldId: targetField.id!,
                sourceFieldName: sourceField.columnName,
                targetFieldName: targetField.columnName,
              }
            : m
        );
        onMappingsChange(updatedMappings);
      } else {
        // 添加新映射
        const newMapping: FieldMapping = {
          sourceFieldId: sourceField.id!,
          targetFieldId: targetField.id!,
          sourceFieldName: sourceField.columnName,
          targetFieldName: targetField.columnName,
          mappingType: 'KEY',
          sortOrder: mappings.length,
        };
        onMappingsChange([...mappings, newMapping]);
      }
    } catch (error) {
      console.error('创建映射时出错:', error);
      return;
    }

    setDraggedField(null);
    setTempLine(null);
  }, [draggedField, mappings, onMappingsChange]);

  // 删除映射
  const handleDeleteMapping = useCallback((index: number) => {
    const updatedMappings = mappings.filter((_, i) => i !== index);
    onMappingsChange(updatedMappings);
  }, [mappings, onMappingsChange]);

  // 更新映射类型
  const handleMappingTypeChange = useCallback((index: number, mappingType: string) => {
    const updatedMappings = mappings.map((m, i) =>
      i === index ? { ...m, mappingType: mappingType as 'KEY' | 'VALUE' | 'TIME' | 'DIMENSION' } : m
    );
    onMappingsChange(updatedMappings);
  }, [mappings, onMappingsChange]);

  // 获取已连接的字段ID
  const mappedFieldIds = useMemo(() => {
    const ids = new Set<number>();
    mappings.forEach((m) => {
      ids.add(m.sourceFieldId);
      ids.add(m.targetFieldId);
    });
    return ids;
  }, [mappings]);

  // 过滤字段列表
  const filteredSourceColumns = useMemo(() => {
    if (!showMappedOnly) return sourceColumns;
    return sourceColumns.filter((col) => col.id && mappedFieldIds.has(col.id));
  }, [sourceColumns, showMappedOnly, mappedFieldIds]);

  const filteredTargetColumns = useMemo(() => {
    if (!showMappedOnly) return targetColumns;
    return targetColumns.filter((col) => col.id && mappedFieldIds.has(col.id));
  }, [targetColumns, showMappedOnly, mappedFieldIds]);

  // 绘制连线
  const renderConnections = useCallback(() => {
    if (!containerRef.current) return null;

    const connections: JSX.Element[] = [];

    mappings.forEach((mapping, index) => {
      const sourcePos = getElementPosition(`source-${mapping.sourceFieldId}`);
      const targetPos = getElementPosition(`target-${mapping.targetFieldId}`);

      if (!sourcePos || !targetPos) {
        console.warn(`无法找到连线元素位置: source-${mapping.sourceFieldId}, target-${mapping.targetFieldId}`);
        return;
      }

      // 计算控制点（贝塞尔曲线）
      const controlOffset = Math.abs(targetPos.x - sourcePos.x) * 0.5;
      const controlPoint1X = sourcePos.x + controlOffset;
      const controlPoint1Y = sourcePos.y;
      const controlPoint2X = targetPos.x - controlOffset;
      const controlPoint2Y = targetPos.y;

      const pathD = `M ${sourcePos.x} ${sourcePos.y} C ${controlPoint1X} ${controlPoint1Y}, ${controlPoint2X} ${controlPoint2Y}, ${targetPos.x} ${targetPos.y}`;

      const getMappingColor = (type: string) => {
        const colors: Record<string, string> = {
          KEY: '#1890ff',
          VALUE: '#52c41a',
          TIME: '#faad14',
          DIMENSION: '#8c8c8c',
        };
        return colors[type] || '#1890ff';
      };

      connections.push(
        <g key={`connection-${mapping.sourceFieldId}-${mapping.targetFieldId}-${index}`}>
          <path
            d={pathD}
            stroke={getMappingColor(mapping.mappingType)}
            strokeWidth="2"
            fill="none"
            opacity="0.8"
            style={{ pointerEvents: 'none' }}
          />
          {/* 删除按钮 - 显示在线段中间 */}
          <foreignObject
            x={(sourcePos.x + targetPos.x) / 2 - 12}
            y={(sourcePos.y + targetPos.y) / 2 - 12}
            width="24"
            height="24"
            style={{ pointerEvents: 'auto' }}
          >
            <div
              style={{
                width: 16,
                height: 16,
                borderRadius: '50%',
                backgroundColor: '#ff4d4f',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                cursor: 'pointer',
                fontSize: 10,
                color: 'white',
                marginLeft: 4,
                marginTop: 4,
                pointerEvents: 'auto',
              }}
              onClick={(e) => {
                e.stopPropagation();
                e.preventDefault();
                handleDeleteMapping(index);
              }}
              title="删除映射"
            >
              ×
            </div>
          </foreignObject>
        </g>
      );
    });

    return connections;
  }, [mappings, getElementPosition, handleDeleteMapping]);

  // 临时拖拽线
  const renderTempLine = useCallback(() => {
    if (!tempLine || !containerRef.current) return null;

    const controlOffset = Math.abs(tempLine.endX - tempLine.startX) * 0.5;
    const pathD = `M ${tempLine.startX} ${tempLine.startY} C ${tempLine.startX + controlOffset} ${tempLine.startY}, ${tempLine.endX - controlOffset} ${tempLine.endY}, ${tempLine.endX} ${tempLine.endY}`;

    return (
      <path
        d={pathD}
        stroke="#1890ff"
        strokeWidth="2"
        strokeDasharray="5,5"
        fill="none"
        opacity="0.6"
        style={{ pointerEvents: 'none' }}
      />
    );
  }, [tempLine]);

  return (
    <div style={{ position: 'relative' }}>
      {/* 控制按钮栏 */}
      <div style={{ marginBottom: 16, display: 'flex', gap: 8, alignItems: 'center', pointerEvents: 'none' }}>
        <Button
          type={showConnections ? 'primary' : 'default'}
          size="small"
          icon={showConnections ? <EyeOutlined /> : <EyeInvisibleOutlined />}
          onClick={() => setShowConnections(!showConnections)}
          style={{ pointerEvents: 'auto' }}
        >
          {showConnections ? '隐藏连线' : '显示连线'}
        </Button>
        <Button
          type={showMappedOnly ? 'primary' : 'default'}
          size="small"
          onClick={() => setShowMappedOnly(!showMappedOnly)}
          style={{ pointerEvents: 'auto' }}
        >
          {showMappedOnly ? '显示全部字段' : '只显示已连接'}
        </Button>
        <span style={{ fontSize: 12, color: '#999', pointerEvents: 'auto' }}>
          已映射: {mappings.length} 个 |
          显示: {filteredSourceColumns.length}/{filteredTargetColumns.length} 个字段
        </span>
      </div>

      {/* 连线层 */}
      {showConnections && (
        <svg
          style={{
            position: 'absolute',
            top: 50,
            left: 0,
            width: '100%',
            height: 'calc(100% - 50px)',
            pointerEvents: 'none',
            zIndex: 5,
          }}
        >
          {renderConnections()}
          {renderTempLine()}
        </svg>
      )}

      {/* 字段列表 */}
      <div
        ref={containerRef}
        style={{
          position: 'relative',
          zIndex: 10,
        }}
        onDragOver={handleDragOver}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between' }}>
          {/* 源表字段列表 */}
          <div style={{ flex: 1, marginRight: 16 }}>
            <h4 style={{ marginBottom: 12, color: '#1890ff' }}>源表字段</h4>
            <div style={{ maxHeight: 400, overflow: 'auto' }}>
              {filteredSourceColumns.map((col) => {
                const isMapped = mappings.some((m) => m.sourceFieldId === col.id);
                const isHovered = hoveredField === `source-${col.id}`;

                return (
                  <div
                    key={col.id}
                    id={`source-${col.id}`}
                    draggable
                    onDragStart={(e) => handleDragStart(e, col, 'source')}
                    onDragEnd={handleDragEnd}
                    onMouseEnter={() => setHoveredField(`source-${col.id}`)}
                    onMouseLeave={() => setHoveredField(null)}
                    onDrop={(e) => handleDrop(e, col, 'source')}
                    style={{
                      padding: '8px 12px',
                      margin: '4px 0',
                      borderRadius: '4px',
                      backgroundColor: isMapped ? '#e6f7ff' : isHovered ? '#f5f5f5' : '#fff',
                      border: `1px solid ${isMapped ? '#1890ff' : isHovered ? '#d9d9d9' : '#d9d9d9'}`,
                      cursor: 'grab',
                      transition: 'all 0.2s',
                    }}
                  >
                    <Space size={8}>
                      <span style={{ fontWeight: 500 }}>{col.columnName}</span>
                      <Tag color="blue" style={{ fontSize: 11, margin: 0 }}>
                        {col.columnType}
                      </Tag>
                      {col.columnComment && (
                        <Tooltip title={col.columnComment}>
                          <span style={{ fontSize: 12, color: '#999' }}>
                            {col.columnComment.length > 10
                              ? col.columnComment.substring(0, 10) + '...'
                              : col.columnComment}
                          </span>
                        </Tooltip>
                      )}
                      {isMapped && (
                        <CloseCircleOutlined
                          style={{ color: '#1890ff', fontSize: 12 }}
                        />
                      )}
                    </Space>
                  </div>
                );
              })}
            </div>
          </div>

          {/* 中间空白区域用于显示连线 */}
          <div style={{ width: 200 }} />

          {/* 目标表字段列表 */}
          <div style={{ flex: 1, marginLeft: 16 }}>
            <h4 style={{ marginBottom: 12, color: '#52c41a' }}>目标表字段</h4>
            <div style={{ maxHeight: 400, overflow: 'auto' }}>
              {filteredTargetColumns.map((col) => {
                const isMapped = mappings.some((m) => m.targetFieldId === col.id);
                const isHovered = hoveredField === `target-${col.id}`;

                return (
                  <div
                    key={col.id}
                    id={`target-${col.id}`}
                    draggable
                    onDragStart={(e) => handleDragStart(e, col, 'target')}
                    onDragEnd={handleDragEnd}
                    onMouseEnter={() => setHoveredField(`target-${col.id}`)}
                    onMouseLeave={() => setHoveredField(null)}
                    onDrop={(e) => handleDrop(e, col, 'target')}
                    style={{
                      padding: '8px 12px',
                      margin: '4px 0',
                      borderRadius: '4px',
                      backgroundColor: isMapped ? '#f6ffed' : isHovered ? '#f5f5f5' : '#fff',
                      border: `1px solid ${isMapped ? '#52c41a' : isHovered ? '#d9d9d9' : '#d9d9d9'}`,
                      cursor: 'grab',
                      transition: 'all 0.2s',
                    }}
                  >
                    <Space size={8}>
                      <span style={{ fontWeight: 500 }}>{col.columnName}</span>
                      <Tag color="green" style={{ fontSize: 11, margin: 0 }}>
                        {col.columnType}
                      </Tag>
                      {col.columnComment && (
                        <Tooltip title={col.columnComment}>
                          <span style={{ fontSize: 12, color: '#999' }}>
                            {col.columnComment.length > 10
                              ? col.columnComment.substring(0, 10) + '...'
                              : col.columnComment}
                          </span>
                        </Tooltip>
                      )}
                      {isMapped && (
                        <CloseCircleOutlined
                          style={{ color: '#52c41a', fontSize: 12 }}
                        />
                      )}
                    </Space>
                  </div>
                );
              })}
            </div>
          </div>
        </div>

        {/* 映射类型说明 */}
        <div style={{ marginTop: 16, padding: 12, backgroundColor: '#f5f5f5', borderRadius: 4 }}>
          <div style={{ fontSize: 12, color: '#666', marginBottom: 8 }}>
            <strong>操作提示：</strong>从左侧或右侧拖拽字段到对面字段即可建立映射
          </div>
          <div style={{ fontSize: 12, color: '#666' }}>
            <strong>映射类型：</strong>
            <Tag color="blue" style={{ marginLeft: 8 }}>KEY 关联键</Tag>
            <Tag color="green" style={{ marginLeft: 4 }}>VALUE 核对值</Tag>
            <Tag color="orange" style={{ marginLeft: 4 }}>TIME 时间</Tag>
            <Tag color="default" style={{ marginLeft: 4 }}>DIMENSION 维度</Tag>
          </div>
        </div>

        {/* 映射列表 */}
        {mappings.length > 0 && (
          <div style={{ marginTop: 16 }}>
            <h4>已建立的映射 ({mappings.length})</h4>
            {mappings.map((mapping, index) => (
              <div
                key={index}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  padding: '8px 12px',
                  margin: '4px 0',
                  backgroundColor: '#fafafa',
                  border: '1px solid #d9d9d9',
                  borderRadius: 4,
                }}
              >
                <span style={{ color: '#1890ff', fontWeight: 500, flex: 1 }}>
                  {mapping.sourceFieldName}
                </span>
                <ArrowRightOutlined style={{ margin: '0 16px', color: '#999' }} />
                <span style={{ color: '#52c41a', fontWeight: 500, flex: 1 }}>
                  {mapping.targetFieldName}
                </span>
                <Select
                  value={mapping.mappingType}
                  onChange={(value) => handleMappingTypeChange(index, value as any)}
                  style={{ width: 120, margin: '0 16px' }}
                  size="small"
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
                  onClick={() => handleDeleteMapping(index)}
                >
                  删除
                </Button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

export default FieldMappingCanvas;
