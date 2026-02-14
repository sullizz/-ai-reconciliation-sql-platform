import React, { useState, useEffect } from 'react';
import { Table, Card, Input, Button, Modal, message, Tag, Space, Descriptions, Tooltip } from 'antd';
import { SearchOutlined, EyeOutlined, CopyOutlined, DeleteOutlined } from '@ant-design/icons';
import { sqlApi } from '@/services';
import type { SqlListItem } from '@/types';
import dayjs from 'dayjs';

const { Search } = Input;

const formatDateTime = (time?: string, format = 'YYYY-MM-DD HH:mm') => {
  if (!time) {
    return '-';
  }
  const value = dayjs(time);
  return value.isValid() ? value.format(format) : '-';
};

const SqlManagement: React.FC = () => {
  const [sqlList, setSqlList] = useState<SqlListItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [pagination, setPagination] = useState({ current: 1, pageSize: 10, total: 0 });
  const [keyword, setKeyword] = useState('');
  const [detailVisible, setDetailVisible] = useState(false);
  const [currentSql, setCurrentSql] = useState<any>(null);

  // 加载SQL列表
  const loadSqlList = async (page = 1, size = 10, searchKeyword = '') => {
    setLoading(true);
    try {
      const result = await sqlApi.list({ page, size, keyword: searchKeyword });
      setSqlList(result.records);
      setPagination({
        current: page,
        pageSize: size,
        total: result.total,
      });
    } catch (error: any) {
      message.error(error.message || '加载失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadSqlList();
  }, []);

  // 查看详情
  const handleViewDetail = async (id: number) => {
    try {
      const detail = await sqlApi.getById(id);
      setCurrentSql(detail);
      setDetailVisible(true);
    } catch (error: any) {
      message.error(error.message || '加载详情失败');
    }
  };

  // 复制SQL
  const handleCopy = (id: number) => {
    Modal.confirm({
      title: '复制核对配置',
      content: (
        <div>
          <div style={{ marginBottom: 8 }}>
            <span style={{ color: '#ff4d4f', marginRight: 4 }}>*</span>
            场景名称
          </div>
          <Input placeholder="请输入新的场景名称" id="copy-name-input" />
        </div>
      ),
      onOk: async () => {
        const name = (document.getElementById('copy-name-input') as HTMLInputElement)?.value;
        if (!name) {
          message.warning('请输入场景名称');
          return Promise.reject();
        }
        try {
          await sqlApi.copy(id, name);
          message.success('复制成功');
          loadSqlList(pagination.current, pagination.pageSize, keyword);
        } catch (error: any) {
          message.error(error.message || '复制失败');
          return Promise.reject();
        }
      },
    });
  };

  // 删除SQL
  const handleDelete = (id: number) => {
    Modal.confirm({
      title: '确认删除',
      content: '确定要删除这条SQL记录吗？',
      onOk: async () => {
        try {
          await sqlApi.delete(id);
          message.success('删除成功');
          loadSqlList(pagination.current, pagination.pageSize, keyword);
        } catch (error: any) {
          message.error(error.message || '删除失败');
        }
      },
    });
  };

  const columns = [
    {
      title: '场景名称',
      dataIndex: 'name',
      key: 'name',
      width: 200,
    },
    {
      title: '核对类型',
      dataIndex: 'checkType',
      key: 'checkType',
      width: 120,
      render: (type: string) => {
        const typeMap: Record<string, { text: string; color: string }> = {
          EQUAL: { text: '数值相等', color: 'blue' },
          RANGE: { text: '数值范围', color: 'green' },
          COUNT: { text: '记录数', color: 'orange' },
          COMPLETENESS: { text: '完整性', color: 'purple' },
        };
        const info = typeMap[type] || { text: type, color: 'default' };
        return <Tag color={info.color}>{info.text}</Tag>;
      },
    },
    {
      title: '核对方式',
      dataIndex: 'checkMode',
      key: 'checkMode',
      width: 100,
      render: (mode: string) => (mode === 'INCREMENTAL' ? '增量' : '全量'),
    },
    {
      title: '涉及表',
      key: 'tables',
      width: 350,
      ellipsis: { showTitle: false },
      render: (_: any, record: SqlListItem) => {
        const sourceText = `源表: ${record.sourceTables.join(', ')}`;
        const targetText = `目标表: ${record.targetTables.join(', ')}`;
        return (
          <Space direction="vertical" size={0}>
            <Tooltip title={sourceText}>
              <div style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                {sourceText}
              </div>
            </Tooltip>
            <Tooltip title={targetText}>
              <div style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                {targetText}
              </div>
            </Tooltip>
          </Space>
        );
      },
    },
    {
      title: '创建时间',
      dataIndex: 'generatedTime',
      key: 'generatedTime',
      width: 180,
      render: (time: string) => formatDateTime(time, 'YYYY-MM-DD HH:mm'),
    },
    {
      title: '操作',
      key: 'action',
      width: 150,
      fixed: 'right' as const,
      render: (_: any, record: SqlListItem) => (
        <Space>
          <Button
            type="link"
            size="small"
            icon={<EyeOutlined />}
            onClick={() => handleViewDetail(record.id)}
          >
            查看
          </Button>
          <Button
            type="link"
            size="small"
            icon={<CopyOutlined />}
            onClick={() => handleCopy(record.id)}
          >
            复制
          </Button>
          <Button
            type="link"
            size="small"
            danger
            icon={<DeleteOutlined />}
            onClick={() => handleDelete(record.id)}
          >
            删除
          </Button>
        </Space>
      ),
    },
  ];

  return (
    <div>
      <Card>
        <Search
          placeholder="搜索场景名称"
          allowClear
          enterButton={<SearchOutlined />}
          size="large"
          onSearch={(value) => loadSqlList(1, pagination.pageSize, value)}
          onChange={(e) => setKeyword(e.target.value)}
          style={{ marginBottom: 16 }}
        />

        <Table
          columns={columns}
          dataSource={sqlList}
          rowKey="id"
          loading={loading}
          pagination={{
            current: pagination.current,
            pageSize: pagination.pageSize,
            total: pagination.total,
            showSizeChanger: true,
            showTotal: (total) => `共 ${total} 条`,
            onChange: (page, size) => loadSqlList(page, size, keyword),
          }}
          scroll={{ x: 1200 }}
        />
      </Card>

      {/* 详情弹窗 */}
      <Modal
        title={currentSql?.config?.name || '核对SQL详情'}
        open={detailVisible}
        onCancel={() => setDetailVisible(false)}
        footer={null}
        width={900}
      >
        {currentSql && (
          <div>
            <Descriptions title="基本信息" bordered column={2} size="small">
              <Descriptions.Item label="场景名称">{currentSql.config?.name}</Descriptions.Item>
              <Descriptions.Item label="创建时间">
                {formatDateTime(currentSql.sql?.generatedTime ?? currentSql.generatedTime, 'YYYY-MM-DD HH:mm:ss')}
              </Descriptions.Item>
              <Descriptions.Item label="核对类型">{currentSql.config?.checkType}</Descriptions.Item>
              <Descriptions.Item label="核对方式">
                {currentSql.config?.checkMode === 'INCREMENTAL' ? '增量' : '全量'}
              </Descriptions.Item>
              <Descriptions.Item label="业务描述" span={2}>
                {currentSql.config?.description || '-'}
              </Descriptions.Item>
            </Descriptions>

            <Descriptions title="涉及表" bordered column={1} size="small" style={{ marginTop: 16 }}>
              {currentSql.tables?.map((t: any) => (
                <Descriptions.Item key={t.id} label={t.tableRole === 'SOURCE' ? '源表' : '目标表'}>
                  {t.tableName} {t.tableComment && `(${t.tableComment})`}
                </Descriptions.Item>
              ))}
            </Descriptions>

            <div style={{ marginTop: 16 }}>
              <h4>字段映射</h4>
              <Space wrap>
                {currentSql.fieldMappings?.map((m: any) => (
                  <Tag key={m.id}>
                    {m.sourceFieldName} → {m.targetFieldName} ({m.mappingType})
                  </Tag>
                ))}
              </Space>
            </div>

            <div style={{ marginTop: 16 }}>
              <h4>生成的SQL</h4>
              <div className="sql-code-container">
                <pre>{currentSql.sql?.sqlContent}</pre>
              </div>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
};

export default SqlManagement;
