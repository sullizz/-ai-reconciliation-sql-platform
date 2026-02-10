# 表管理模块设计

## 功能定义
在域管理的基础上，用户可以查看、新增、更新域下的所有表。通过粘贴Hive建表DDL语句，系统自动解析表名、字段、类型、注释等信息。

## 核心功能

### 1. 表管理入口
- 在域管理画布中，**双击域节点**打开右侧面板
- 面板展示该域下的所有表列表
- 点击"添加表"按钮打开表创建对话框

### 2. 表创建/编辑流程

```
┌─────────────────────────────────────────────────────┐
│  表信息对话框                                         │
├─────────────────────────────────────────────────────┤
│  表名: [输入框，DDL解析后自动填充]                    │
│  表描述: [输入框]                                     │
│  --------------------------------------------------  │
│  DDL语句: [大文本框，粘贴Hive建表语句]                │
│           [解析按钮]                                  │
│  --------------------------------------------------  │
│  字段列表: [解析后自动展示]                           │
│  ┌─────────────────────────────────────────────┐   │
│  │ 字段名   │ 类型     │ 注释      │ 主键 │ 必填 │   │
│  ├─────────────────────────────────────────────┤   │
│  │ order_id │ BIGINT   │ 订单ID    │ ✓   │     │   │
│  │ amount   │ DECIMAL  │ 订单金额  │     │ ✓   │   │
│  └─────────────────────────────────────────────┘   │
│  [取消]  [保存]                                      │
└─────────────────────────────────────────────────────┘
```

### 3. DDL解析功能
系统需要解析Hive DDL语句，提取以下信息：
- 表名
- 字段名
- 字段类型（BIGINT, DECIMAL, STRING, DATE等）
- 字段注释
- 分区字段
- 主键字段（通过COMMENT标识）

**支持的Hive DDL语法示例：**
```sql
CREATE TABLE IF NOT EXISTS order_detail (
    order_id BIGINT COMMENT '订单ID',
    pay_amount DECIMAL(18,2) COMMENT '支付金额',
    order_status INT COMMENT '订单状态',
    create_time DATETIME COMMENT '创建时间'
) COMMENT '订单明细表'
PARTITIONED BY (dt STRING COMMENT '日期分区')
STORED AS ORC;
```

### 4. 表操作
| 操作 | 说明 |
|------|------|
| 新增表 | 在域下添加新表 |
| 编辑表 | 修改表信息、重新解析DDL |
| 删除表 | 删除表（需确认是否被核对规则引用） |
| 查看字段 | 展开表查看字段列表 |

## 数据模型

```sql
-- 表信息表
CREATE TABLE table_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    domain_id BIGINT NOT NULL COMMENT '所属域ID',
    table_name VARCHAR(100) NOT NULL COMMENT '表名',
    table_comment VARCHAR(500) COMMENT '表注释',
    ddl_text TEXT COMMENT '原始DDL语句',
    database_name VARCHAR(100) COMMENT 'Hive数据库名',
    created_by VARCHAR(50),
    created_time DATETIME,
    updated_time DATETIME,
    INDEX idx_domain_id (domain_id),
    UNIQUE KEY uk_domain_table (domain_id, table_name)
) COMMENT '表信息表';

-- 字段信息表
CREATE TABLE column_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    table_id BIGINT NOT NULL COMMENT '所属表ID',
    column_name VARCHAR(100) NOT NULL COMMENT '字段名',
    column_type VARCHAR(50) COMMENT '字段类型',
    column_comment VARCHAR(500) COMMENT '字段注释',
    is_partition TINYINT DEFAULT 0 COMMENT '是否分区字段',
    is_primary TINYINT DEFAULT 0 COMMENT '是否主键',
    is_required TINYINT DEFAULT 0 COMMENT '是否必填',
    sort_order INT COMMENT '字段顺序',
    INDEX idx_table_id (table_id)
) COMMENT '字段信息表';
```

## DDL解析逻辑

```java
/**
 * Hive DDL解析器
 */
public class HiveDDLParser {

    /**
     * 解析DDL语句
     */
    public TableParseResult parse(String ddl, Long domainId) {
        // 1. 提取表名: CREATE TABLE [IF NOT EXISTS] table_name
        // 2. 提取表注释: COMMENT 'xxx'
        // 3. 提取分区字段: PARTITIONED BY (...)
        // 4. 解析字段列表
        // 5. 提取字段注释: COMMENT 'xxx'
        return result;
    }

    /**
     * 字段类型映射
     */
    private String normalizeType(String rawType) {
        // BIGINT, INT, DECIMAL, STRING, DATE, DATETIME, DOUBLE
        // 统一转换为标准类型
    }
}
```

## 前端页面结构

```
表管理面板（右侧抽屉）
├── 头部
│   ├── 域名称
│   └── 添加表按钮
├── 表列表
│   ├── 表卡片
│   │   ├── 表名 + 表注释
│   │   ├── 字段数量
│   │   ├── 分区信息
│   │   └── [编辑][删除]
│   └── ...（更多表）
└── 表详情（点击表卡片展开）
    ├── 字段列表表格
    └── DDL预览
```

## 表/字段数据结构

```typescript
interface TableInfo {
  id: string;
  domainId: string;
  tableName: string;
  tableComment: string;
  ddlText: string;
  databaseName?: string;
  columns: ColumnInfo[];
  partitions: string[];  // 分区字段名列表
  createTime: string;
}

interface ColumnInfo {
  id: string;
  tableId: string;
  columnName: string;
  columnType: string;
  columnComment: string;
  isPartition: boolean;
  isPrimary: boolean;
  isRequired: boolean;
  sortOrder: number;
}
```

## API接口

```
POST   /api/tables                创建表
GET    /api/domains/{id}/tables   获取域下的表列表
GET    /api/tables/{id}           获取表详情
PUT    /api/tables/{id}           更新表
DELETE /api/tables/{id}           删除表
POST   /api/tables/parse-ddl      解析DDL语句
GET    /api/tables/{id}/columns   获取表字段列表
```

## 核对场景中的表选择

后续在核对配置中，用户选择表时需要展示：
- 表名、表注释
- 字段列表（用于连线）
- 分区字段信息（用于SQL生成时的分区裁剪）
