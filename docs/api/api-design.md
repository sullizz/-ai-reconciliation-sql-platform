# API接口设计

## 基础信息

| 项目 | 说明 |
|------|------|
| 协议 | HTTP/HTTPS |
| 数据格式 | JSON |
| 字符编码 | UTF-8 |
| 基础路径 | /api |
| 认证方式 | Token（待定） |

## 通用响应格式

```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": 1706712000000
}
```

## API清单

### 1. 域管理 API

```
POST   /api/domains              创建域
GET    /api/domains              获取域列表
GET    /api/domains/{id}         获取域详情
PUT    /api/domains/{id}         更新域
DELETE /api/domains/{id}         删除域
POST   /api/domains/relations    创建域关系（连线）
DELETE /api/domains/relations/{id}  删除域关系
GET    /api/domains/tree         获取域树结构
PUT    /api/domains/layout       保存画布布局
```

### 2. 表管理 API

```
POST   /api/tables                创建表
GET    /api/domains/{id}/tables   获取域下的表列表
GET    /api/tables/{id}           获取表详情
PUT    /api/tables/{id}           更新表
DELETE /api/tables/{id}           删除表
POST   /api/tables/parse-ddl      解析DDL语句
GET    /api/tables/{id}/columns   获取表字段列表
```

### 3. 核对配置 API

```
POST   /api/reconciliation/configs      创建核对配置
GET    /api/reconciliation/configs      获取核对配置列表
GET    /api/reconciliation/configs/{id} 获取核对配置详情
PUT    /api/reconciliation/configs/{id} 更新核对配置
DELETE /api/reconciliation/configs/{id} 删除核对配置
POST   /api/reconciliation/field-mapping AI推荐字段映射
POST   /api/reconciliation/validate     验证核对配置
```

### 4. AI生成 SQL API

```
POST   /api/ai/generate-sql          生成SQL（首次）
POST   /api/ai/continue-chat         继续对话优化SQL
GET    /api/ai/conversation/{id}     获取对话历史
POST   /api/ai/validate-sql          验证SQL语法
```

### 5. SQL管理 API

```
GET    /api/reconciliation/sqls        获取SQL列表
GET    /api/reconciliation/sqls/{id}   获取SQL详情
POST   /api/reconciliation/sqls/{id}/copy  复制SQL配置
```

---

## 详细接口定义

### 1. 域管理

#### 1.1 创建域
**POST** `/api/domains`

**请求体：**
```json
{
  "name": "订单域",
  "description": "订单相关业务",
  "parentId": null,
  "positionX": 100,
  "positionY": 200
}
```

**响应：**
```json
{
  "code": 200,
  "data": {
    "id": "1",
    "name": "订单域",
    "description": "订单相关业务",
    "parentId": null,
    "positionX": 100,
    "positionY": 200,
    "createdTime": "2026-01-31T14:30:00"
  }
}
```

#### 1.2 获取域列表
**GET** `/api/domains`

**响应：**
```json
{
  "code": 200,
  "data": [
    {
      "id": "1",
      "name": "订单域",
      "description": "订单相关业务",
      "parentId": null,
      "tableCount": 5,
      "positionX": 100,
      "positionY": 200
    }
  ]
}
```

#### 1.3 保存画布布局
**PUT** `/api/domains/layout`

**请求体：**
```json
{
  "nodes": [
    {"id": "1", "positionX": 100, "positionY": 200}
  ],
  "edges": [
    {"id": "e1", "source": "1", "target": "2"}
  ]
}
```

---

### 2. 表管理

#### 2.1 创建表
**POST** `/api/tables`

**请求体：**
```json
{
  "domainId": "1",
  "tableName": "order_detail",
  "tableComment": "订单明细表",
  "ddlText": "CREATE TABLE order_detail (...)"
}
```

**响应：**
```json
{
  "code": 200,
  "data": {
    "id": "1",
    "domainId": "1",
    "tableName": "order_detail",
    "tableComment": "订单明细表",
    "columns": [
      {
        "id": "c1",
        "columnName": "order_id",
        "columnType": "BIGINT",
        "columnComment": "订单ID",
        "isPrimary": true
      }
    ],
    "partitions": ["dt"]
  }
}
```

#### 2.2 解析DDL
**POST** `/api/tables/parse-ddl`

**请求体：**
```json
{
  "ddlText": "CREATE TABLE order_detail (\n  order_id BIGINT COMMENT '订单ID'\n)..."
}
```

**响应：**
```json
{
  "code": 200,
  "data": {
    "tableName": "order_detail",
    "tableComment": "订单明细表",
    "columns": [
      {
        "columnName": "order_id",
        "columnType": "BIGINT",
        "columnComment": "订单ID"
      }
    ],
    "partitions": ["dt"]
  }
}
```

---

### 3. 核对配置

#### 3.1 创建核对配置
**POST** `/api/reconciliation/configs`

**请求体：**
```json
{
  "name": "订单金额核对",
  "description": "核对订单与支付金额",
  "sourceTables": [
    {"tableId": "1", "alias": "src"}
  ],
  "targetTables": [
    {"tableId": "2", "alias": "tgt"}
  ],
  "fieldMappings": [
    {
      "sourceFieldId": "f1",
      "targetFieldId": "f2",
      "mappingType": "KEY"
    }
  ],
  "checkType": ["RANGE"],
  "checkMode": "INCREMENTAL",
  "timeField": "order_time",
  "tolerance": 0.01
}
```

#### 3.2 AI推荐字段映射
**POST** `/api/reconciliation/field-mapping`

**请求体：**
```json
{
  "sourceTableId": "1",
  "targetTableId": "2"
}
```

**响应：**
```json
{
  "code": 200,
  "data": {
    "mappings": [
      {
        "sourceField": {"id": "f1", "name": "order_id", "comment": "订单ID"},
        "targetField": {"id": "f2", "name": "pay_order_id", "comment": "订单ID"},
        "confidence": 0.95,
        "reason": "字段名相似"
      }
    ]
  }
}
```

---

### 4. AI生成SQL

#### 4.1 生成SQL（首次）
**POST** `/api/ai/generate-sql`

**请求体：**
```json
{
  "configId": "1",
  "userDescription": "核对本周新下单且已支付的订单金额"
}
```

**响应（流式）：**
```json
{
  "code": 200,
  "data": {
    "conversationId": "conv_123",
    "sql": "SELECT ...",
    "isComplete": true,
    "hasQuestion": false,
    "suggestions": ["建议添加分区字段过滤"]
  }
}
```

#### 4.2 继续对话
**POST** `/api/ai/continue-chat`

**请求体：**
```json
{
  "conversationId": "conv_123",
  "userMessage": "按订单号汇总"
}
```

---

### 5. SQL管理

#### 5.1 获取SQL列表
**GET** `/api/reconciliation/sqls?page=1&size=10&keyword=订单`

**响应：**
```json
{
  "code": 200,
  "data": {
    "total": 25,
    "list": [
      {
        "id": "1",
        "name": "订单金额核对",
        "description": "核对订单与支付金额",
        "checkType": "RANGE",
        "checkMode": "INCREMENTAL",
        "createdAt": "2026-01-31T14:30:00"
      }
    ]
  }
}
```

#### 5.2 获取SQL详情
**GET** `/api/reconciliation/sqls/{id}`

**响应：**
```json
{
  "code": 200,
  "data": {
    "id": "1",
    "name": "订单金额核对",
    "description": "核对订单与支付金额",
    "sql": "SELECT ...",
    "config": {...},
    "fieldMappings": [...]
  }
}
```

---

## 错误码

| 错误码 | 说明 |
|--------|------|
| 200 | 成功 |
| 400 | 参数错误 |
| 401 | 未授权 |
| 403 | 禁止访问 |
| 404 | 资源不存在 |
| 500 | 服务器错误 |
| 1001 | DDL解析失败 |
| 1002 | AI服务不可用 |
| 1003 | SQL生成失败 |
