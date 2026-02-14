import React, { useCallback, useState } from 'react';
import {
  Steps,
  Form,
  Button,
  Radio,
  InputNumber,
  Input,
  Space,
  message,
  Spin,
  Alert,
  Modal,
} from 'antd';
import {
  SaveOutlined,
  ThunderboltOutlined,
} from '@ant-design/icons';
import { configApi, aiApi, sqlApi } from '@/services';
import type { TableInfo, FieldMapping, GenerateSqlResponse } from '@/types';
import MappingFlowCanvas from '@/components/MappingFlowCanvas';
import {
  DESCRIPTION_REQUIRED_ERROR,
  resolveConfigFormValues,
} from './reconciliationConfigFormValues';

const { TextArea } = Input;

const CONFIG_FORM_FIELDS = ['description', 'checkType', 'checkMode', 'tolerance'];

type SqlChatMessage = {
  role: 'user' | 'assistant';
  content: string;
  timestamp: number;
};

const ReconciliationConfig: React.FC = () => {
  const [currentStep, setCurrentStep] = useState(0);
  const [tables, setTables] = useState<TableInfo[]>([]);
  const [mappings, setMappings] = useState<FieldMapping[]>([]);
  const [generatedSql, setGeneratedSql] = useState('');
  const [isGenerating, setIsGenerating] = useState(false);
  const [isRecommending, setIsRecommending] = useState(false);
  const [suggestions, setSuggestions] = useState<string[]>([]);
  const [conversationId, setConversationId] = useState<string | null>(null);
  const [chatMessages, setChatMessages] = useState<SqlChatMessage[]>([]);
  const [chatInput, setChatInput] = useState('');
  const [isChatting, setIsChatting] = useState(false);
  const [pendingQuestion, setPendingQuestion] = useState<string | null>(null);
  const [configId, setConfigId] = useState<number | null>(null);
  const [form] = Form.useForm();

  const handleMappingCanvasChange = useCallback((savedTables: TableInfo[], savedMappings: FieldMapping[]) => {
    setTables(savedTables);
    setMappings(savedMappings);
  }, []);

  // 构建配置请求
  const buildConfigPayload = (sceneName?: string, values?: Record<string, any>) => {
    const formValues = values || form.getFieldsValue();
    const sourceTableIds = new Set<number>();
    const targetTableIds = new Set<number>();

    mappings.forEach((mapping) => {
      if (mapping.sourceTableId !== undefined) {
        sourceTableIds.add(mapping.sourceTableId);
      }
      if (mapping.targetTableId !== undefined) {
        targetTableIds.add(mapping.targetTableId);
      }
    });

    let sourceAliasIndex = 1;
    let targetAliasIndex = 1;

    const tableRequests = tables
      .filter((table): table is TableInfo & { id: number } => table.id !== undefined)
      .map((table) => {
        const tableId = table.id;
        const isSource = sourceTableIds.has(tableId);
        const isTarget = targetTableIds.has(tableId);
        const tableRole: 'SOURCE' | 'TARGET' = isSource || !isTarget ? 'SOURCE' : 'TARGET';
        const tableAlias = tableRole === 'SOURCE' ? `src${sourceAliasIndex++}` : `tgt${targetAliasIndex++}`;

        return {
          tableId,
          tableRole,
          tableAlias,
        };
      });

    const fieldMappingRequests = mappings.map((mapping) => ({
      sourceTableId: mapping.sourceTableId,
      sourceFieldId: mapping.sourceFieldId,
      targetTableId: mapping.targetTableId,
      targetFieldId: mapping.targetFieldId,
      mappingType: mapping.mappingType,
    }));

    return {
      name: sceneName?.trim() || `核对场景-${new Date().toISOString().slice(0, 19).replace('T', ' ')}`,
      description: formValues.description?.trim(),
      checkType: formValues.checkType || 'EQUAL',
      checkMode: formValues.checkMode || 'INCREMENTAL',
      tolerance: formValues.tolerance,
      joinType: 'INNER',
      tables: tableRequests,
      fieldMappings: fieldMappingRequests,
    };
  };

  // 确保配置已落库，返回可用configId
  const ensureConfigPersisted = async (sceneName?: string, values?: Record<string, any>) => {
    if (tables.length === 0) {
      throw new Error('请先添加表');
    }
    if (mappings.length === 0) {
      throw new Error('请先配置字段映射');
    }

    const formValues = resolveConfigFormValues(form, values || (await form.validateFields(CONFIG_FORM_FIELDS)));

    const payload = buildConfigPayload(sceneName, formValues);

    if (configId) {
      await configApi.update(configId, payload);
      return configId;
    }

    const created = await configApi.create(payload) as number | { id?: number };
    const createdId = typeof created === 'number' ? created : created?.id;
    if (!createdId) {
      throw new Error('创建核对配置失败');
    }

    setConfigId(createdId);
    return createdId;
  };

  // AI推荐字段映射
  const handleRecommendMapping = async () => {
    if (tables.length < 2) {
      message.warning('请至少添加两张表');
      return;
    }

    try {
      setIsRecommending(true);

      // 使用前两张表进行推荐
      const recommendations = await configApi.recommendFieldMapping(
        tables[0].id!,
        tables[1].id!
      );

      const newMappings: FieldMapping[] = recommendations.map((r, index) => ({
        sourceTableId: tables[0].id,
        sourceFieldId: r.sourceField.id,
        targetTableId: tables[1].id,
        targetFieldId: r.targetField.id,
        mappingType: 'KEY',
        sortOrder: index,
        sourceFieldName: r.sourceField.name,
        targetFieldName: r.targetField.name,
      }));

      setMappings(newMappings);
      const hasLlmSource = recommendations.some((item) => item.recommendationSource === 'LLM');
      const sourceText = hasLlmSource ? 'LLM' : '规则回退';
      message.success(`已推荐 ${newMappings.length} 个字段映射（来源：${sourceText}）`);
    } catch (error: any) {
      message.error(error.message || '推荐失败');
    } finally {
      setIsRecommending(false);
    }
  };

  // 生成SQL
  const handleGenerateSql = async () => {
    if (tables.length === 0) {
      message.warning('请先添加表');
      return;
    }

    if (mappings.length === 0) {
      message.warning('请先配置字段映射');
      return;
    }

    let values: Record<string, any>;
    try {
      values = resolveConfigFormValues(form, await form.validateFields(CONFIG_FORM_FIELDS));
    } catch (error: any) {
      message.warning(error.message || DESCRIPTION_REQUIRED_ERROR);
      return;
    }

    setCurrentStep(2);
    setGeneratedSql('');
    setSuggestions([]);
    setConversationId(null);
    setChatMessages([]);
    setChatInput('');
    setPendingQuestion(null);
    setIsGenerating(true);

    try {
      const currentConfigId = await ensureConfigPersisted(undefined, values);
      const response = await aiApi.generateSql({
        configId: currentConfigId,
        userDescription: values.description,
      });

      setGeneratedSql(response.sql);
      setSuggestions(response.suggestions || []);
      setConversationId(response.conversationId || null);
      const nextPendingQuestion = response.hasQuestion && response.question
        ? response.question
        : null;
      setPendingQuestion(nextPendingQuestion);
      setChatMessages([
        {
          role: 'user',
          content: values.description?.trim() || '请生成核对SQL',
          timestamp: Date.now(),
        },
        {
          role: 'assistant',
          content: nextPendingQuestion || 'SQL已生成，你可以在下方继续输入修改要求。',
          timestamp: Date.now() + 1,
        },
      ]);
      message.success('SQL生成成功');
    } catch (error: any) {
      setCurrentStep(2);
      message.error(error.message || '生成失败');
    } finally {
      setIsGenerating(false);
    }
  };

  const handleContinueChat = async () => {
    const userMessage = chatInput.trim();
    if (!userMessage) {
      message.warning('请输入你希望调整SQL的诉求');
      return;
    }

    if (!conversationId) {
      message.warning('当前会话不存在，请先点击“生成SQL”');
      return;
    }

    setIsChatting(true);
    setChatMessages((prev) => [
      ...prev,
      {
        role: 'user',
        content: userMessage,
        timestamp: Date.now(),
      },
    ]);
    setChatInput('');

    try {
      const response = await aiApi.continueChat({
        conversationId,
        userMessage,
      });

      applyChatResponse(response);
      message.success(response.sqlUpdated === false ? '已返回解释' : 'SQL已根据你的要求更新');
    } catch (error: any) {
      message.error(error.message || '继续对话失败');
    } finally {
      setIsChatting(false);
    }
  };

  const applyChatResponse = (response: GenerateSqlResponse) => {
    if (response.sqlUpdated === true && response.sql) {
      setGeneratedSql(response.sql);
    }
    setSuggestions(response.suggestions || []);
    if (response.conversationId) {
      setConversationId(response.conversationId);
    }

    const assistantMessage = response.hasQuestion && response.question
      ? response.question
      : (response.assistantMessage?.trim()
        || (response.sqlUpdated === false
          ? '已完成原因说明，如需改SQL请继续描述你的修改诉求。'
          : '已完成SQL调整，请查看上方最新SQL。'));

    setPendingQuestion(response.hasQuestion && response.question ? response.question : null);
    setChatMessages((prev) => [
      ...prev,
      {
        role: 'assistant',
        content: assistantMessage,
        timestamp: Date.now(),
      },
    ]);
  };

  // 保存SQL
  const handleSaveSql = async () => {
    let sceneName = '';

    Modal.confirm({
      title: '保存核对SQL',
      content: (
        <Form layout="vertical" requiredMark>
          <Form.Item label="场景名称" required>
            <TextArea
              placeholder="请输入场景名称"
              rows={2}
              onChange={(event) => {
                sceneName = event.target.value;
              }}
            />
          </Form.Item>
        </Form>
      ),
      onOk: async () => {
        try {
          const values = resolveConfigFormValues(form, await form.validateFields(CONFIG_FORM_FIELDS));
          const currentConfigId = await ensureConfigPersisted(sceneName, values);

          await sqlApi.save({
            configId: currentConfigId,
            name: sceneName.trim() || undefined,
            description: values.description?.trim(),
            sqlContent: generatedSql,
          });
          message.success('保存成功');
        } catch (error: any) {
          message.error(error.message || '保存失败');
        }
      },
    });
  };

  const steps = [
    {
      title: '配置表和映射',
      content: (
        <div>
          <div style={{ marginBottom: 16 }}>
            <Button
              type="primary"
              ghost
              icon={<ThunderboltOutlined />}
              onClick={handleRecommendMapping}
              loading={isRecommending}
            >
              AI智能推荐映射
            </Button>
          </div>

          <Spin spinning={isRecommending} tip="AI正在推荐字段映射...">
            <MappingFlowCanvas
              initialTables={tables}
              initialMappings={mappings}
              onChange={handleMappingCanvasChange}
              onSave={handleMappingCanvasChange}
              onNext={() => setCurrentStep(1)}
            />
          </Spin>
        </div>
      ),
    },
    {
      title: '配置参数',
      content: (
        <>
          <Form.Item label="业务场景描述" name="description" required>
            <TextArea
              rows={4}
              placeholder="请描述您的核对场景，例如：核对本周新下单且已支付的订单金额，容差±0.01"
            />
          </Form.Item>

          <Form.Item label="核对类型" name="checkType" initialValue="EQUAL">
            <Radio.Group>
              <Radio value="EQUAL">数值相等</Radio>
              <Radio value="RANGE">数值范围</Radio>
              <Radio value="COUNT">记录数</Radio>
              <Radio value="COMPLETENESS">完整性</Radio>
            </Radio.Group>
          </Form.Item>

          <Form.Item label="核对方式" name="checkMode" initialValue="INCREMENTAL">
            <Radio.Group>
              <Radio value="INCREMENTAL">增量核对</Radio>
              <Radio value="FULL">全量核对</Radio>
            </Radio.Group>
          </Form.Item>

          <Form.Item label="容差范围" name="tolerance">
            <InputNumber placeholder="例如：0.01" style={{ width: '100%' }} />
          </Form.Item>
        </>
      ),
    },
    {
      title: '生成SQL',
      content: (
        <div>
          {isGenerating ? (
            <div style={{ textAlign: 'center', padding: 40 }}>
              <Spin size="large" />
              <div style={{ marginTop: 16 }}>AI正在生成SQL...</div>
            </div>
          ) : generatedSql ? (
            <>
              <div className="sql-code-container">
                <pre>{generatedSql}</pre>
              </div>

              {suggestions.length > 0 && (
                <Alert
                  message="建议"
                  description={
                    <ul>
                      {suggestions.map((s, i) => (
                        <li key={i}>{s}</li>
                      ))}
                    </ul>
                  }
                  type="info"
                  showIcon
                  style={{ marginTop: 16 }}
                />
              )}

              <div
                style={{
                  marginTop: 16,
                  border: '1px solid #f0f0f0',
                  borderRadius: 8,
                  padding: 12,
                  background: '#fafafa',
                }}
              >
                <div style={{ fontWeight: 500, marginBottom: 8 }}>继续对话修改SQL</div>

                {pendingQuestion && (
                  <Alert
                    type="warning"
                    showIcon
                    style={{ marginBottom: 12 }}
                    message="LLM需要你补充信息"
                    description={pendingQuestion}
                  />
                )}

                <div
                  style={{
                    maxHeight: 200,
                    overflowY: 'auto',
                    border: '1px solid #e8e8e8',
                    borderRadius: 6,
                    background: '#fff',
                    padding: 10,
                    marginBottom: 12,
                  }}
                >
                  {chatMessages.length === 0 ? (
                    <div style={{ color: '#999' }}>你可以直接输入“增加分区过滤条件”“把关联改成LEFT JOIN”等修改诉求。</div>
                  ) : (
                    chatMessages.map((chatMessage) => (
                      <div
                        key={`${chatMessage.role}-${chatMessage.timestamp}`}
                        style={{
                          marginBottom: 8,
                          textAlign: chatMessage.role === 'user' ? 'right' : 'left',
                        }}
                      >
                        <span
                          style={{
                            display: 'inline-block',
                            maxWidth: '92%',
                            padding: '8px 10px',
                            borderRadius: 6,
                            background: chatMessage.role === 'user' ? '#e6f4ff' : '#f6ffed',
                            color: '#262626',
                            whiteSpace: 'pre-wrap',
                          }}
                        >
                          {chatMessage.content}
                        </span>
                      </div>
                    ))
                  )}
                </div>

                <Form.Item label="修改诉求" required style={{ marginBottom: 8 }}>
                  <TextArea
                    rows={3}
                    value={chatInput}
                    onChange={(event) => setChatInput(event.target.value)}
                    placeholder="例如：为什么这里用FULL OUTER JOIN？ / 把时间范围改成最近7天并改成LEFT JOIN"
                  />
                </Form.Item>

                <div style={{ textAlign: 'right' }}>
                  <Button
                    type="primary"
                    loading={isChatting}
                    onClick={handleContinueChat}
                    disabled={!conversationId}
                  >
                    发送给LLM
                  </Button>
                </div>
              </div>

              <div style={{ marginTop: 24, textAlign: 'center' }}>
                <Space>
                  <Button type="primary" icon={<SaveOutlined />} onClick={handleSaveSql}>
                    保存SQL
                  </Button>
                </Space>
              </div>
            </>
          ) : (
            <div style={{ textAlign: 'center', padding: 40, color: '#999' }}>
              请先完成配置并生成SQL
            </div>
          )}
        </div>
      ),
    },
  ];

  return (
    <div>
      <Steps current={currentStep} style={{ marginBottom: 32 }}>
        {steps.map((step, index) => (
          <Steps.Step key={index} title={step.title} />
        ))}
      </Steps>

      <Form form={form} layout="vertical" requiredMark>
        <div style={{ minHeight: 400 }}>{steps[currentStep].content}</div>
      </Form>

      <div style={{ marginTop: 24 }}>
        {currentStep > 0 && currentStep < 2 && (
          <Button style={{ marginRight: 8 }} onClick={() => setCurrentStep(currentStep - 1)}>
            上一步
          </Button>
        )}
        {currentStep === 1 && (
          <Button type="primary" icon={<ThunderboltOutlined />} onClick={handleGenerateSql}>
            生成SQL
          </Button>
        )}
      </div>
    </div>
  );
};

export default ReconciliationConfig;
