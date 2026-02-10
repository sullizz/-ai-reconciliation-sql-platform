# AI对话与SQL生成模块设计

## 功能定义
用户配置好核对字段和参数后，AI根据业务场景描述生成高质量的Hive核对SQL。支持快速生成初版，可选继续对话优化。

## 核心流程

```
┌─────────────────────────────────────────────────────────────────────┐
│  AI生成SQL                                                          │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  1. 用户输入：业务场景描述 + 核对配置                                 │
│     ┌──────────────────────────────────────────────────────────┐   │
│     │ 场景：核对本周新下单且已支付的订单金额，误差范围±0.01    │   │
│     │ 源表：order_detail (order_id, amount, order_time)        │   │
│     │ 目标表：payment_detail (pay_order_id, pay_amount, ...)   │   │
│     │ 连线：order_id↔pay_order_id, amount↔pay_amount           │   │
│     │ 配置：增量核对，时间字段order_time，容差0.01              │   │
│     └──────────────────────────────────────────────────────────┘   │
│                                                                     │
│  2. AI分析（内部）                                                  │
│     ├── 理解业务需求：金额相等性核对，带容差                         │
│     ├── 理解数据关系：通过order_id关联                              │
│     ├── 理解核对范围：本周数据（增量）                              │
│     └── 确定SQL结构：LEFT JOIN + WHERE条件过滤                      │
│                                                                     │
│  3. AI生成SQL（流式输出）                                           │
│     ┌──────────────────────────────────────────────────────────┐   │
│     │ AI正在思考...                                             │   │
│     │ → 根据您的需求，我将生成订单金额与支付金额的核对SQL...     │   │
│     │ → 需要确认：核对维度是按订单还是按日期汇总？               │   │
│     └──────────────────────────────────────────────────────────┘   │
│                                                                     │
│  4. 用户确认（如有疑问）                                            │
│     ┌──────────────────────────────────────────────────────────┐   │
│     │ 用户：按订单号汇总                                        │   │
│     └──────────────────────────────────────────────────────────┘   │
│                                                                     │
│  5. AI完成生成                                                      │
│     ┌──────────────────────────────────────────────────────────┐   │
│     │ -- 订单金额与支付金额核对SQL                               │   │
│     │ -- 核对类型：金额相等性核对，容差±0.01                     │   │
│     │ -- 生成时间：2026-01-31                                    │   │
│     │                                                            │   │
│     │ SELECT                                                      │   │
│     │   src.order_id,                                            │   │
│     │   src.amount AS order_amount,                              │   │
│     │   tgt.pay_amount,                                          │   │
│     │   ABS(src.amount - tgt.pay_amount) AS diff_amount          │   │
│     │ FROM order_detail src                                      │   │
│     │ LEFT JOIN payment_detail tgt                               │   │
│     │   ON src.order_id = tgt.pay_order_id                       │   │
│     │ WHERE src.order_time >= '2026-01-24'                       │   │
│     │   AND src.order_status = 1  -- 已支付                      │   │
│     │   AND ABS(src.amount - tgt.pay_amount) > 0.01  -- 差异记录 │   │
│     │ ORDER BY diff_amount DESC;                                 │   │
│     │                                                            │   │
│     │ [复制SQL] [继续对话调整] [保存]                             │   │
│     └──────────────────────────────────────────────────────────┘   │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

## AI Prompt设计

### 系统提示词（System Prompt）

```
你是一个Hive SQL专家，专门生成数据核对SQL。你的任务是：

1. 理解用户的业务核对需求
2. 根据提供的表结构和字段映射关系，生成高质量的核对SQL
3. 如果需求不明确，主动向用户提问

## 核对类型说明
- 数值相等：两个表的数值字段应该完全一致
- 数值范围：允许一定的误差范围（容差）
- 记录数：核对两张表的记录数是否一致
- 完整性：源表记录在目标表中的覆盖情况

## SQL生成要求
1. 使用分区裁剪：优先使用分区字段过滤数据
2. 合理使用JOIN：根据核对类型选择INNER/LEFT/FULL JOIN
3. 添加注释：说明SQL的用途和关键逻辑
4. 格式化：缩进清晰，关键字大写
5. 性能优化：避免全表扫描，合理使用索引字段

## Hive注意事项
- 分区字段通常命名为 dt/dt_date/date_day 等
- 常用函数：ABS, COALESCE, SUM, COUNT, DATE_DIFF
- JOIN时注意数据倾斜，可考虑使用 MAPJOINHint
```

### 用户输入结构

```json
{
  "userDescription": "核对本周新下单且已支付的订单金额",
  "tables": [
    {
      "role": "SOURCE",
      "name": "order_detail",
      "columns": [
        {"name": "order_id", "type": "BIGINT", "comment": "订单ID"},
        {"name": "amount", "type": "DECIMAL(18,2)", "comment": "订单金额"},
        {"name": "order_time", "type": "DATETIME", "comment": "下单时间"},
        {"name": "order_status", "type": "INT", "comment": "订单状态"}
      ],
      "partitions": ["dt"]
    },
    {
      "role": "TARGET",
      "name": "payment_detail",
      "columns": [
        {"name": "pay_order_id", "type": "BIGINT", "comment": "订单ID"},
        {"name": "pay_amount", "type": "DECIMAL(18,2)", "comment": "支付金额"}
      ],
      "partitions": ["dt"]
    }
  ],
  "fieldMappings": [
    {"source": "order_id", "target": "pay_order_id", "type": "KEY"},
    {"source": "amount", "target": "pay_amount", "type": "VALUE"}
  ],
  "config": {
    "checkType": ["RANGE"],
    "checkMode": "INCREMENTAL",
    "timeField": "order_time",
    "tolerance": 0.01
  }
}
```

## AI交互模式

### 模式1：快速生成（默认）
- AI根据已有信息快速生成SQL
- 不主动提问，直接输出结果
- 用户后续可选择继续对话

### 模式2：对话优化
- 用户对生成的SQL不满意
- AI根据用户反馈调整SQL
- 支持多轮对话直到满意

## AI可能的问题示例

| 场景 | AI问题 |
|------|--------|
| 核对维度不明确 | "是按订单号核对，还是按日期汇总核对？" |
| 过滤条件不明确 | "需要过滤哪些状态的订单？(如：已支付、已完成)" |
| 时间范围不明确 | "增量核对的时间范围是什么？(如：最近7天、本月)" |
| 容差不明确 | "金额核对允许的误差范围是多少？" |
| JOIN方式不明确 | "需要核对目标表中不存在的记录吗？" |

## SQL生成引擎逻辑

```java
/**
 * SQL生成引擎
 */
public class SQLGenerationEngine {

    /**
     * 主流程：生成核对SQL
     */
    public SQLGenerationResult generate(ReconciliationConfig config) {
        // 1. 构建AI Prompt
        String prompt = buildPrompt(config);

        // 2. 调用AI模型（GLM/DeepSeek）
        AIResponse response = callAIModel(prompt);

        // 3. 解析AI返回的SQL
        String sql = parseSQLFromResponse(response);

        // 4. SQL后处理
        sql = postProcessSQL(sql, config);

        // 5. 返回结果
        return SQLGenerationResult.builder()
            .sql(sql)
            .conversationHistory(response.getHistory())
            .suggestions(response.getSuggestions())
            .build();
    }

    /**
     * 继续对话优化SQL
     */
    public SQLGenerationResult continueChat(
            String conversationId,
            String userMessage) {
        // 加载对话历史
        // 追加用户新消息
        // 调用AI继续生成
        // 返回新的SQL
    }

    /**
     * SQL后处理：格式化、添加提示
     */
    private String postProcessSQL(String sql, ReconciliationConfig config) {
        // 1. 格式化SQL（统一缩进、关键字大写）
        // 2. 添加注释头
        // 3. 验证SQL语法
        return formattedSQL;
    }
}
```

## 前端交互设计

### SQL展示区域
```typescript
interface SQLDisplayProps {
  sql: string;
  isStreaming: boolean;
  suggestions: string[];
  onCopy: () => void;
  onContinueChat: () => void;
  onSave: () => void;
}
```

### 对话区域
```typescript
interface ChatMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  timestamp: string;
  sqlSnapshot?: string;  // AI生成的SQL快照
}
```

## API接口

```
POST   /api/ai/generate-sql          生成SQL（首次）
POST   /api/ai/continue-chat         继续对话优化
GET    /api/ai/conversation/{id}     获取对话历史
POST   /api/ai/validate-sql          验证SQL语法
```

## SQL保存流程

用户确认SQL后：
1. 点击"保存"按钮
2. 弹出对话框输入"核对场景名称"
3. 保存核对配置 + 生成的SQL到数据库
4. 跳转到"SQL管理"页面

## 错误处理

| 错误场景 | 处理方式 |
|----------|----------|
| AI服务不可用 | 友好提示 + 降级到规则生成 |
| SQL语法错误 | AI自动修复 + 提示用户 |
| 超时 | 显示"正在思考中..."动画 |
| AI不理解需求 | 引导用户提供更多信息 |
