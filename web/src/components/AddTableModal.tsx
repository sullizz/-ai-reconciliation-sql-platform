import React, { useState, useEffect } from 'react';
import { Alert, Modal, Form, Input, Button, message, Tag } from 'antd';
import { ThunderboltOutlined } from '@ant-design/icons';
import { tableApi } from '@/services';

interface AddTableModalProps {
  visible: boolean;
  domainId: number;
  domainName: string;
  onClose: () => void;
  onSuccess: () => void;
}

const AddTableModal: React.FC<AddTableModalProps> = ({
  visible,
  domainId,
  domainName,
  onClose,
  onSuccess,
}) => {
  const [form] = Form.useForm();
  const [ddlText, setDdlText] = useState('');
  const [parsedInfo, setParsedInfo] = useState<any>(null);
  const [loading, setLoading] = useState(false);

  // 重置表单
  useEffect(() => {
    if (!visible) {
      setDdlText('');
      setParsedInfo(null);
      form.resetFields();
    }
  }, [visible]);

  // 自动添加fdm分区字段
  const handleAddFdmPartitions = () => {
    const fdmPartitionSQL = `PARTITIONED BY (dp string COMMENT 'dp', dt String COMMENT 'dt', end_date String COMMENT 'end_date')
  ROW FORMAT DELIMITED
  FIELDS TERMINATED BY '\\t'
STORED AS ORC
tblproperties ('orc.compress'='SNAPPY');`;

    // 检查是否已经包含 PARTITIONED BY
    if (ddlText.toUpperCase().includes('PARTITIONED BY')) {
      message.warning('DDL语句中已包含 PARTITIONED BY，无需重复添加');
      return;
    }

    // 追加分区字段SQL
    setDdlText(ddlText.trimEnd() + '\n' + fdmPartitionSQL);
    message.success('已自动添加 fdm 分区字段');
  };

  // 解析DDL
  const handleParseDDL = async () => {
    if (!ddlText.trim()) {
      message.warning('请输入DDL语句');
      return;
    }

    try {
      setLoading(true);
      const result = await tableApi.parseDDL(ddlText);
      setParsedInfo(result);
      form.setFieldsValue({
        tableName: result.tableName,
        tableComment: result.tableComment,
      });
      message.success('DDL解析成功');
    } catch (error: any) {
      message.error(error.message || 'DDL解析失败');
    } finally {
      setLoading(false);
    }
  };

  // 提交创建表
  const handleSubmit = async () => {
    if (!parsedInfo) {
      message.warning('请先解析DDL语句');
      return;
    }

    try {
      await tableApi.create({
        domainId,
        tableName: parsedInfo.tableName,
        tableComment: parsedInfo.tableComment,
        ddlText,
      });
      message.success('表创建成功');
      onSuccess();
      handleCancel();
    } catch (error: any) {
      message.error(error.message || '创建失败');
    }
  };

  const handleCancel = () => {
    setDdlText('');
    setParsedInfo(null);
    form.resetFields();
    onClose();
  };

  return (
    <Modal
      title={`添加表 - ${domainName}`}
      open={visible}
      onCancel={handleCancel}
      width={600}
      footer={[
        <Button key="cancel" onClick={handleCancel}>
          取消
        </Button>,
        <Button key="parse" onClick={handleParseDDL} loading={loading}>
          解析DDL
        </Button>,
        <Button key="submit" type="primary" onClick={handleSubmit} disabled={!parsedInfo}>
          创建
        </Button>,
      ]}
    >
      <Form form={form} layout="vertical" requiredMark>
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message="系统会在录入时自动过滤拉链元数据字段"
          description="如 start_date、change_code、source_ip、source_db、source_tb、etl_time 等字段将被自动剔除，不参与后续字段映射推荐。"
        />

        <Form.Item label="Hive DDL语句" required>
          <Input.TextArea
            placeholder="请输入CREATE TABLE语句，例如：&#10;CREATE TABLE order_detail (&#10;  order_id BIGINT COMMENT '订单ID',&#10;  amount DECIMAL(18,2) COMMENT '金额'&#10;)"
            rows={8}
            value={ddlText}
            onChange={(e) => setDdlText(e.target.value)}
          />
          <div style={{ marginTop: 8 }}>
            <Button
              type="dashed"
              icon={<ThunderboltOutlined />}
              onClick={handleAddFdmPartitions}
              block
            >
              自动加入 fdm 分区字段
            </Button>
          </div>
        </Form.Item>

        {parsedInfo && (
          <>
            <Form.Item label="表名">
              <Input disabled value={parsedInfo.tableName} />
            </Form.Item>
            <Form.Item label="表注释">
              <Input.TextArea disabled value={parsedInfo.tableComment || ''} rows={2} />
            </Form.Item>
            <Form.Item label="字段列表">
              <div style={{ maxHeight: 200, overflow: 'auto', border: '1px solid #d9d9d9', padding: 8 }}>
                {parsedInfo.columns?.map((col: any, idx: number) => (
                  <div key={idx} style={{ marginBottom: 4, paddingBottom: 4, borderBottom: '1px solid #f0f0f0' }}>
                    <span style={{ color: '#1890ff', marginRight: 8 }}>{col.columnName}</span>
                    <span style={{ color: '#52c41a', marginRight: 8 }}>{col.columnType}</span>
                    <span style={{ color: '#999' }}>{col.columnComment || ''}</span>
                    {col.isPrimary && <span style={{ marginLeft: 8, color: '#faad14' }}>[主键]</span>}
                  </div>
                ))}
              </div>
            </Form.Item>
            {parsedInfo.partitions && parsedInfo.partitions.length > 0 && (
              <Form.Item label="分区字段">
                {parsedInfo.partitions.map((p: string) => (
                  <Tag key={p} color="blue" style={{ marginRight: 4 }}>
                    {p}
                  </Tag>
                ))}
              </Form.Item>
            )}
          </>
        )}
      </Form>
    </Modal>
  );
};

export default AddTableModal;
