# AI API 配置指南

## 支持的AI提供商

### 1. 智谱 GLM (默认)

1. 访问 [智谱AI开放平台](https://open.bigmodel.cn/)
2. 注册并获取 API Key
3. 配置环境变量：

```bash
export AI_PROVIDER=glm
export AI_API_KEY=your_api_key_here
export AI_MODEL=glm-4
export AI_MOCK=false
```

### 2. DeepSeek

1. 访问 [DeepSeek Platform](https://platform.deepseek.com/)
2. 注册并获取 API Key
3. 配置环境变量：

```bash
export AI_PROVIDER=deepseek
export AI_API_KEY=your_api_key_here
export AI_MODEL=deepseek-chat
export AI_MOCK=false
```

## 启动项目

配置好API密钥后，重新启动项目：

```bash
# 方式1：使用环境变量
export AI_API_KEY=your_api_key_here
export AI_MOCK=false
mvn spring-boot:run

# 方式2：直接在命令行设置
AI_MOCK=false AI_API_KEY=your_api_key_here mvn spring-boot:run
```

## 测试API连接

启动后，可以通过以下接口测试：

```bash
# 生成SQL
curl -X POST http://localhost:8080/api/ai/generate-sql \
  -H "Content-Type: application/json" \
  -d '{"userDescription":"核对订单和结算表的金额一致性"}'
```

## 注意事项

- 请妥善保管您的API密钥，不要提交到代码仓库
- 建议使用环境变量或配置文件管理密钥
- 模拟模式（AI_MOCK=true）无需真实密钥，可用于功能测试
