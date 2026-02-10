# 核对配置模块设计

## 功能定义
这是整个平台最核心的交互模块。用户选择需要核对的表，通过可视化连线的方式配置字段核对关系，并设置核对参数。

## 核心功能

### 1. 核对流程概览

```
┌─────────────────────────────────────────────────────────────────────┐
│  核对配置                                                           │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  步骤1: 选择核对表                                                  │
│  ┌─────────────────────┐              ┌─────────────────────┐       │
│  │  [选择源表]          │     →       │  [选择目标表]        │       │
│  │  order_detail       │              │  payment_detail     │       │
│  └─────────────────────┘              └─────────────────────┘       │
│                                                                     │
│  步骤2: 连接核对字段                                                │
│  ┌──────────────────┐       ┌──────────────────┐                   │
│  │  源表字段         │  ──→  │  目标表字段       │                   │
│  │  ┌────────────┐  │       │  ┌────────────┐  │                   │
│  │  │order_id    │  │       │  │pay_order_id│  │                   │
│  │  │amount      │  │──────→│  │pay_amount  │  │                   │
│  │  │order_time  │  │       │  │pay_time    │  │                   │
│  │  └────────────┘  │       │  └────────────┘  │                   │
│  └──────────────────┘       └──────────────────┘                   │
│                                                                     │
│  步骤3: 配置核对参数                                                │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │ 核对类型:    [√数值相等] [√数值范围] [√记录数] [√完整性]      │  │
│  │ 核对方式:    (•)增量核对  ( )全量核对                         │  │
│  │ 时间字段:    [order_time              ]                      │  │
│  │ 核对维度:    [按订单号  ] [按日期    ]                       │  │
│  │ 容差范围:    [±0.01]                                           │  │
│  │ ┌─────────────────────────────────────────────────────────┐  │  │
│  │ │ 业务场景: [模板选择 ▼]                                  │  │  │
│  │ │                                                     │  │  │
│  │ │ [快速生成SQL]                                          │  │  │
│  │ └─────────────────────────────────────────────────────────┘  │  │
│  └──────────────────────────────────────────────────────────────┘  │
│                                                                     │
│  [上一步]  [生成SQL]                                                │
└─────────────────────────────────────────────────────────────────────┘
```

### 2. 表选择
- 从域中选择：点击域 → 展开表列表 → 选择表
- 搜索选择：支持按表名/注释搜索
- 支持选择多个表（多表链路核对场景）

### 3. 字段连线交互

**左右分屏布局：**
```
┌────────────────────┐    ┌────────────────────┐
│  源表: order_detail│    │目标表:payment_detail│
├────────────────────┤    ├────────────────────┤
│ ○ order_id (主键)  │◄──►│ ○ pay_order_id     │
│ ○ amount           │◄──►│ ○ pay_amount       │
│ ○ order_status     │    │ ○ pay_status       │
│ ○ order_time       │◄──►│ ○ pay_time         │
│ ○ create_time      │    │ ○ create_time      │
└────────────────────┘    └────────────────────┘
     拖拽连线 → → →
```

**AI智能推荐：**
- 基于字段名相似度（order_id ≈ pay_order_id）
- 基于字段类型相同
- 基于字段注释相似
- 用户可以接受推荐，或手动调整

### 4. 核对配置分级

**基础配置（默认展开）：**
```typescript
interface BasicConfig {
  // 核对类型
  checkType: ('EQUAL' | 'RANGE' | 'COUNT' | 'COMPLETENESS')[];
  // 核对方式
  checkMode: 'INCREMENTAL' | 'FULL';
  // 增量核对时的时间字段
  timeField?: string;
  // 核对维度（GROUP BY字段）
  groupByFields?: string[];
  // 容差范围
  tolerance?: number;
}
```

**高级配置（可展开）：**
```typescript
interface AdvancedConfig {
  // 自定义过滤条件（WHERE条件）
  filterConditions?: string;
  // 自定义聚合函数
  customAgg?: string;
  // UDF函数
  udfFunctions?: string[];
  // 分区裁剪
  partitionFilter?: string;
  // JOIN类型（INNER/LEFT/FULL）
  joinType?: 'INNER' | 'LEFT' | 'FULL';
}
```

### 5. 业务场景描述

**模板选择：**
```
┌────────────────────────────────────────────────┐
│ 业务场景                                      │
├────────────────────────────────────────────────┤
│ [选择常用模板 ▼]                              │
│  - 金额核对：订单金额 vs 支付金额              │
│  - 订单量核对：订单数 vs 支付数                │
│  - 完整性核对：订单在支付表中的覆盖情况        │
│  - 自定义场景...                              │
├────────────────────────────────────────────────┤
│                                                │
│ [详细描述输入框 - 用户补充具体需求]           │
│ 例如：需要核对本周新下单且已支付的订单金额    │
│                                                │
└────────────────────────────────────────────────┘
```

## 核对类型详解

| 核对类型 | 说明 | SQL示例 |
|----------|------|---------|
| 数值相等 | 源表和目标表的数值字段完全一致 | `WHERE src.amount != tgt.amount` |
| 数值范围 | 允许一定误差范围 | `WHERE ABS(src.amount - tgt.amount) > 0.01` |
| 记录数 | 核对两张表的记录数是否一致 | `COUNT(*) FROM src` vs `COUNT(*) FROM tgt` |
| 完整性 | 源表记录在目标表中的覆盖情况 | `LEFT JOIN ... WHERE tgt.id IS NULL` |

## 数据模型

```sql
-- 核对配置表
CREATE TABLE reconciliation_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL COMMENT '核对场景名称',
    description TEXT COMMENT '业务场景描述',
    check_type VARCHAR(50) COMMENT 'EQUAL,RANGE,COUNT,COMPLETENESS',
    check_mode VARCHAR(20) DEFAULT 'INCREMENTAL' COMMENT 'INCREMENTAL,FULL',
    time_field VARCHAR(100) COMMENT '增量时间字段',
    group_by_fields TEXT COMMENT '核对维度，逗号分隔',
    tolerance DECIMAL(10,4) COMMENT '容差范围',
    filter_conditions TEXT COMMENT '过滤条件',
    partition_filter TEXT COMMENT '分区过滤',
    join_type VARCHAR(20) DEFAULT 'INNER' COMMENT 'JOIN类型',
    created_by VARCHAR(50),
    created_time DATETIME,
    updated_time DATETIME
) COMMENT '核对配置表';

-- 核对表关系表
CREATE TABLE reconciliation_table (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_id BIGINT NOT NULL COMMENT '核对配置ID',
    table_id BIGINT NOT NULL COMMENT '表ID',
    table_role VARCHAR(20) COMMENT 'SOURCE,TARGET',
    table_alias VARCHAR(50) COMMENT '表别名，如src,tgt',
    sort_order INT,
    INDEX idx_config_id (config_id)
) COMMENT '核对涉及的表';

-- 核对字段关系表（连线）
CREATE TABLE reconciliation_field_mapping (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_id BIGINT NOT NULL COMMENT '核对配置ID',
    source_field_id BIGINT COMMENT '源字段ID',
    target_field_id BIGINT COMMENT '目标字段ID',
    mapping_type VARCHAR(50) COMMENT 'KEY,VALUE,TIME,DIMENSION',
    sort_order INT,
    INDEX idx_config_id (config_id)
) COMMENT '核对字段映射关系';
```

## 前端数据结构

```typescript
// 核对配置状态
interface ReconciliationConfig {
  id?: string;
  name: string;
  description: string;
  sourceTables: TableSelection[];
  targetTables: TableSelection[];
  fieldMappings: FieldMapping[];
  basicConfig: BasicConfig;
  advancedConfig: AdvancedConfig;
}

interface TableSelection {
  tableId: string;
  tableName: string;
  alias: string;  // src, tgt, src2, tgt2...
  columns: ColumnInfo[];
}

interface FieldMapping {
  id: string;
  sourceField: {
    tableId: string;
    columnId: string;
    columnName: string;
  };
  targetField: {
    tableId: string;
    columnId: string;
    columnName: string;
  };
  mappingType: 'KEY' | 'VALUE' | 'TIME' | 'DIMENSION';
}
```

## API接口

```
POST   /api/reconciliation/configs      创建核对配置
GET    /api/reconciliation/configs      获取核对配置列表
GET    /api/reconciliation/configs/{id} 获取核对配置详情
PUT    /api/reconciliation/configs/{id} 更新核对配置
DELETE /api/reconciliation/configs/{id} 删除核对配置
POST   /api/reconciliation/field-mapping AI推荐字段映射
POST   /api/reconciliation/validate     验证核对配置
```

## 多表链路核对场景

支持超过2张表的链路核对，例如：
```
订单域 → 支付域 → 结算域
order_detail → payment_detail → settlement_detail
```

在这种场景下，用户需要：
1. 选择多张表
2. 依次配置相邻表之间的字段映射
3. 系统生成链路JOIN的SQL
