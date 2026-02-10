import React, { useMemo, useState } from 'react';
import {
  Alert,
  Button,
  Checkbox,
  Form,
  Input,
  Modal,
  Radio,
  Select,
  Table,
  message,
} from 'antd';
import { DeleteOutlined, PlusOutlined } from '@ant-design/icons';
import { tableApi } from '@/services';
import type { TableInfo } from '@/types';

type EditMode = 'DDL' | 'FIELDS';

interface EditTableModalProps {
  visible: boolean;
  table: TableInfo | null;
  domainId: number;
  onClose: () => void;
  onSuccess: () => void;
}

interface EditableColumn {
  key: string;
  columnName: string;
  columnType: string;
  columnComment?: string;
  isPrimary?: boolean;
  isPartition?: boolean;
}

const COLUMN_TYPE_OPTIONS = [
  'STRING',
  'BIGINT',
  'INT',
  'DOUBLE',
  'DECIMAL(18,2)',
  'BOOLEAN',
  'TIMESTAMP',
  'DATE',
];

const EditTableModal: React.FC<EditTableModalProps> = ({
  visible,
  table,
  domainId,
  onClose,
  onSuccess,
}) => {
  const [form] = Form.useForm();
  const [loading, setLoading] = useState(false);
  const [editMode, setEditMode] = useState<EditMode>('FIELDS');
  const [ddlText, setDdlText] = useState('');
  const [columns, setColumns] = useState<EditableColumn[]>([]);

  const resetFromTable = (targetTable: TableInfo | null) => {
    if (!targetTable) {
      form.resetFields();
      setDdlText('');
      setColumns([]);
      setEditMode('FIELDS');
      return;
    }

    form.setFieldsValue({
      tableName: targetTable.tableName,
      tableComment: targetTable.tableComment,
    });
    setDdlText(targetTable.ddlText || '');
    setColumns((targetTable.columns || []).map((column, index) => ({
      key: `${column.id ?? 'new'}-${index}`,
      columnName: column.columnName,
      columnType: column.columnType,
      columnComment: column.columnComment,
      isPrimary: Boolean(column.isPrimary),
      isPartition: Boolean(column.isPartition),
    })));
    setEditMode('FIELDS');
  };

  React.useEffect(() => {
    if (visible) {
      resetFromTable(table);
    }
  }, [visible, table]);

  const handleAddColumn = () => {
    setColumns((prev) => [
      ...prev,
      {
        key: `new-${Date.now()}`,
        columnName: '',
        columnType: 'STRING',
        columnComment: '',
        isPrimary: false,
        isPartition: false,
      },
    ]);
  };

  const hasDuplicateColumnName = useMemo(() => {
    const nameCount = new Map<string, number>();
    columns.forEach((column) => {
      const key = (column.columnName || '').trim().toLowerCase();
      if (!key) {
        return;
      }
      nameCount.set(key, (nameCount.get(key) || 0) + 1);
    });
    return (name: string) => {
      const key = (name || '').trim().toLowerCase();
      if (!key) {
        return false;
      }
      return (nameCount.get(key) || 0) > 1;
    };
  }, [columns]);

  const handleDeleteColumn = (columnKey: string) => {
    setColumns((prev) => prev.filter((column) => column.key !== columnKey));
  };

  const updateColumn = (columnKey: string, patch: Partial<EditableColumn>) => {
    setColumns((prev) => prev.map((column) => (
      column.key === columnKey ? { ...column, ...patch } : column
    )));
  };

  const validateColumns = () => {
    if (columns.length === 0) {
      throw new Error('至少保留一个字段');
    }

    const duplicateNameSet = new Set<string>();

    columns.forEach((column, index) => {
      const displayIndex = index + 1;
      const normalizedName = column.columnName?.trim();
      const normalizedType = column.columnType?.trim();

      if (!normalizedName) {
        throw new Error(`第 ${displayIndex} 行字段名不能为空`);
      }
      if (!normalizedType) {
        throw new Error(`第 ${displayIndex} 行字段类型不能为空`);
      }

      const duplicateKey = normalizedName.toLowerCase();
      if (duplicateNameSet.has(duplicateKey)) {
        throw new Error(`字段名重复：${normalizedName}`);
      }
      duplicateNameSet.add(duplicateKey);
    });
  };

  const buildDdlFromFields = (tableName: string, tableComment?: string) => {
    const normalizeComment = (comment?: string) => (comment || '').replace(/'/g, "''");

    const fieldLines = columns
      .filter((column) => !column.isPartition)
      .map((column) => {
        const comment = normalizeComment(column.columnComment);
        const primaryKeySuffix = column.isPrimary ? ' PRIMARY KEY' : '';
        return `  ${column.columnName.trim()} ${column.columnType.trim()}${primaryKeySuffix} COMMENT '${comment}'`;
      });

    const partitionFields = columns.filter((column) => column.isPartition);

    const ddlParts = [
      `CREATE TABLE ${tableName.trim()} (`,
      `${fieldLines.join(',\n')}`,
      ')',
    ];

    const normalizedTableComment = normalizeComment(tableComment);
    if (normalizedTableComment) {
      ddlParts.push(`COMMENT '${normalizedTableComment}'`);
    }

    if (partitionFields.length > 0) {
      const partitionContent = partitionFields
        .map((column) => `${column.columnName.trim()} ${column.columnType.trim()} COMMENT '${normalizeComment(column.columnComment)}'`)
        .join(', ');
      ddlParts.push(`PARTITIONED BY (${partitionContent})`);
    }

    return ddlParts.join('\n');
  };

  const editableColumns = useMemo(() => columns, [columns]);

  const handleSubmit = async () => {
    if (!table) {
      return;
    }

    try {
      const values = await form.validateFields();
      let nextDdlText = ddlText;

      if (editMode === 'DDL') {
        if (!ddlText.trim()) {
          throw new Error('DDL语句不能为空');
        }
      } else {
        validateColumns();
        nextDdlText = buildDdlFromFields(values.tableName, values.tableComment);
      }

      setLoading(true);

      await tableApi.update(table.id!, {
        domainId,
        tableName: values.tableName,
        tableComment: values.tableComment,
        ddlText: nextDdlText,
      });

      message.success('表更新成功');
      onSuccess();
      handleClose();
    } catch (error: any) {
      message.error(error.message || '更新失败');
    } finally {
      setLoading(false);
    }
  };

  const handleClose = () => {
    form.resetFields();
    onClose();
  };

  const columnsDefinition = [
    {
      title: (
        <>
          <span style={{ color: '#ff4d4f' }}>*</span>
          字段名
        </>
      ),
      dataIndex: 'columnName',
      key: 'columnName',
      render: (_: string, record: EditableColumn) => (
        <Input
          status={hasDuplicateColumnName(record.columnName) ? 'error' : undefined}
          value={record.columnName}
          placeholder="如 order_id"
          onChange={(event) => updateColumn(record.key, { columnName: event.target.value })}
        />
      ),
    },
    {
      title: (
        <>
          <span style={{ color: '#ff4d4f' }}>*</span>
          字段类型
        </>
      ),
      dataIndex: 'columnType',
      key: 'columnType',
      width: 200,
      render: (_: string, record: EditableColumn) => (
        <Select
          value={record.columnType}
          onChange={(value) => updateColumn(record.key, { columnType: value })}
          options={COLUMN_TYPE_OPTIONS.map((item) => ({ label: item, value: item }))}
          style={{ width: '100%' }}
          showSearch
        />
      ),
    },
    {
      title: '字段注释',
      dataIndex: 'columnComment',
      key: 'columnComment',
      render: (_: string, record: EditableColumn) => (
        <Input
          value={record.columnComment}
          placeholder="字段业务含义"
          onChange={(event) => updateColumn(record.key, { columnComment: event.target.value })}
        />
      ),
    },
    {
      title: '主键',
      key: 'isPrimary',
      width: 90,
      render: (_: string, record: EditableColumn) => (
        <Checkbox
          checked={Boolean(record.isPrimary)}
          onChange={(event) => updateColumn(record.key, { isPrimary: event.target.checked })}
        />
      ),
    },
    {
      title: '分区',
      key: 'isPartition',
      width: 90,
      render: (_: string, record: EditableColumn) => (
        <Checkbox
          checked={Boolean(record.isPartition)}
          onChange={(event) => updateColumn(record.key, { isPartition: event.target.checked })}
        />
      ),
    },
    {
      title: '操作',
      key: 'actions',
      width: 90,
      render: (_: string, record: EditableColumn) => (
        <Button
          danger
          type="text"
          icon={<DeleteOutlined />}
          onClick={() => handleDeleteColumn(record.key)}
        >
          删除
        </Button>
      ),
    },
  ];

  return (
    <Modal
      title="编辑表"
      open={visible}
      onOk={handleSubmit}
      onCancel={handleClose}
      confirmLoading={loading}
      width={980}
    >
      <Form form={form} layout="vertical" requiredMark>
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message="系统会在保存时自动过滤拉链元数据字段"
          description="如 start_date、change_code、source_ip、source_db、source_tb、etl_time 等字段将被自动剔除，不参与后续字段映射推荐。"
        />

        <Form.Item
          label="表名"
          name="tableName"
          rules={[{ required: true, message: '请输入表名' }]}
        >
          <Input placeholder="请输入表名" />
        </Form.Item>

        <Form.Item label="表注释" name="tableComment">
          <Input.TextArea placeholder="请输入表注释" rows={2} />
        </Form.Item>

        <Form.Item label="编辑方式" required>
          <Radio.Group
            value={editMode}
            onChange={(event) => setEditMode(event.target.value as EditMode)}
          >
            <Radio value="FIELDS">字段编辑（可增删字段）</Radio>
            <Radio value="DDL">直接编辑DDL</Radio>
          </Radio.Group>
        </Form.Item>

        {editMode === 'DDL' ? (
          <Form.Item label="DDL语句" required>
            <Input.TextArea
              value={ddlText}
              rows={12}
              onChange={(event) => setDdlText(event.target.value)}
              placeholder="请输入完整DDL语句"
            />
          </Form.Item>
        ) : (
          <>
            <div style={{ marginBottom: 8, display: 'flex', justifyContent: 'space-between' }}>
              <span>
                字段列表
                <span style={{ marginLeft: 8, color: '#8c8c8c', fontSize: 12 }}>
                  （可删除/新增字段，并手动设置主键、分区）
                </span>
              </span>
              <Button type="dashed" icon={<PlusOutlined />} onClick={handleAddColumn}>
                新增字段
              </Button>
            </div>

            <Table
              rowKey="key"
              dataSource={editableColumns}
              columns={columnsDefinition}
              pagination={false}
              size="small"
              scroll={{ x: 900, y: 320 }}
            />
          </>
        )}
      </Form>
    </Modal>
  );
};

export default EditTableModal;
