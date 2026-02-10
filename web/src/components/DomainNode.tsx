import React from 'react';
import { Handle, NodeProps, Position } from 'reactflow';
import { Badge, Popconfirm } from 'antd';
import { DatabaseOutlined, DeleteOutlined } from '@ant-design/icons';
import {
  DOMAIN_HANDLE_DIRECTIONS,
  DOMAIN_HANDLE_IDS,
  DomainHandleDirection,
  DomainNodeData,
} from '@/types';

const HANDLE_BASE_STYLE: React.CSSProperties = {
  width: '12px',
  height: '12px',
  borderRadius: '50%',
  background: '#fff',
  border: '2px solid #667eea',
  cursor: 'pointer',
  pointerEvents: 'all',
  transition: 'all 0.2s ease',
};

const HANDLE_POSITION_STYLE: Record<DomainHandleDirection, React.CSSProperties> = {
  top: { top: 0, left: '50%', transform: 'translate(-50%, -50%)' },
  right: { right: 0, top: '50%', transform: 'translate(50%, -50%)' },
  bottom: { bottom: 0, left: '50%', transform: 'translate(-50%, 50%)' },
  left: { left: 0, top: '50%', transform: 'translate(-50%, -50%)' },
};

const HANDLE_POSITION: Record<DomainHandleDirection, Position> = {
  top: Position.Top,
  right: Position.Right,
  bottom: Position.Bottom,
  left: Position.Left,
};

const HANDLE_ACTIVE_SOURCE_STYLE: React.CSSProperties = {
  border: '2px solid #fa8c16',
  background: '#fff7e6',
};

const HANDLE_ACTIVE_TARGET_STYLE: React.CSSProperties = {
  border: '2px solid #13c2c2',
  background: '#e6fffb',
};

const HANDLE_ACTIVE_BOTH_STYLE: React.CSSProperties = {
  border: '2px solid #eb2f96',
  background: '#fff0f6',
};

const HANDLE_CONNECTING_SOURCE_STYLE: React.CSSProperties = {
  border: '2px solid #fa8c16',
  background: '#fff7e6',
  boxShadow: '0 0 0 4px rgba(250, 140, 22, 0.2)',
};

const HANDLE_CONNECTING_TARGET_STYLE: React.CSSProperties = {
  border: '2px solid #52c41a',
  background: '#f6ffed',
  boxShadow: '0 0 0 4px rgba(82, 196, 26, 0.2)',
};

const DomainNode: React.FC<NodeProps<DomainNodeData>> = ({ id, data }) => {
  const [hoveredHandle, setHoveredHandle] = React.useState<DomainHandleDirection | null>(null);

  const renderHandle = (direction: DomainHandleDirection) => {
    const isSourceActive = data.activeSourceHandle === direction;
    const isTargetActive = data.activeTargetHandle === direction;
    const isConnectingSource = data.connectingSourceNodeId === id && data.connectingSourceHandle === direction;
    const isConnectingTarget = Boolean(data.connectingSourceNodeId) && data.connectingSourceNodeId !== id && data.isConnectableTarget;
    const isHovered = hoveredHandle === direction;
    const baseTransform = HANDLE_POSITION_STYLE[direction].transform;

    let activeStyle: React.CSSProperties = {};

    if (isSourceActive && isTargetActive) {
      activeStyle = HANDLE_ACTIVE_BOTH_STYLE;
    } else if (isSourceActive) {
      activeStyle = HANDLE_ACTIVE_SOURCE_STYLE;
    } else if (isTargetActive) {
      activeStyle = HANDLE_ACTIVE_TARGET_STYLE;
    }

    if (isConnectingSource) {
      activeStyle = {
        ...activeStyle,
        ...HANDLE_CONNECTING_SOURCE_STYLE,
      };
    } else if (isConnectingTarget) {
      activeStyle = {
        ...activeStyle,
        ...HANDLE_CONNECTING_TARGET_STYLE,
      };
    }

    return (
      <Handle
        key={DOMAIN_HANDLE_IDS[direction]}
        id={DOMAIN_HANDLE_IDS[direction]}
        type="source"
        position={HANDLE_POSITION[direction]}
        onMouseEnter={() => setHoveredHandle(direction)}
        onMouseLeave={() => setHoveredHandle((current) => (current === direction ? null : current))}
        onClick={(event) => {
          event.stopPropagation();
          data.onHandleClick?.({ nodeId: id, direction });
        }}
        style={{
          ...HANDLE_POSITION_STYLE[direction],
          ...HANDLE_BASE_STYLE,
          ...activeStyle,
          ...(isHovered
            ? {
                boxShadow: '0 0 0 4px rgba(102, 126, 234, 0.18)',
                transform: `${baseTransform} scale(1.08)`,
              }
            : {}),
          zIndex: 10,
        }}
      />
    );
  };

  return (
    <div
      style={{
        padding: '16px 24px',
        borderRadius: '8px',
        background:
          data.connectingSourceNodeId && data.isConnectableTarget && data.connectingSourceNodeId !== id
            ? 'linear-gradient(135deg, #52c41a 0%, #389e0d 100%)'
            : 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
        color: 'white',
        minWidth: '160px',
        boxShadow:
          data.connectingSourceNodeId && data.isConnectableTarget && data.connectingSourceNodeId !== id
            ? '0 0 0 3px rgba(82, 196, 26, 0.35), 0 8px 18px rgba(56, 158, 13, 0.25)'
            : '0 2px 8px rgba(0, 0, 0, 0.1)',
        position: 'relative',
        transition: 'all 0.2s ease',
      }}
    >
      {data.onDelete && (
        <Popconfirm
          title="确定删除该域吗？"
          description="删除后将无法恢复，且该域下的表和关系也会被删除"
          onConfirm={(event) => {
            event?.stopPropagation();
            data.onDelete?.(data.domain.id!);
          }}
          onCancel={(event) => event?.stopPropagation()}
          okText="确定"
          cancelText="取消"
        >
          <DeleteOutlined
            style={{
              position: 'absolute',
              top: '4px',
              right: '4px',
              fontSize: '14px',
              cursor: 'pointer',
              opacity: 0.7,
            }}
            onClick={(event) => event.stopPropagation()}
            onMouseEnter={(event) => {
              event.currentTarget.style.opacity = '1';
              event.currentTarget.style.color = '#ff4d4f';
            }}
            onMouseLeave={(event) => {
              event.currentTarget.style.opacity = '0.7';
              event.currentTarget.style.color = 'white';
            }}
          />
        </Popconfirm>
      )}

      {DOMAIN_HANDLE_DIRECTIONS.map(renderHandle)}

      <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
        <DatabaseOutlined style={{ fontSize: 20 }} />
        <span style={{ fontWeight: 500 }}>{data.label}</span>
        {data.domain.tableCount !== undefined && (
          <Badge count={data.domain.tableCount} size="small" offset={[10, 0]} />
        )}
      </div>
    </div>
  );
};

export default DomainNode;
