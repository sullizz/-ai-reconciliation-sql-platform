# 数据模型设计

## ER图

```
┌─────────────┐         ┌──────────────┐         ┌─────────────────┐
│   domain    │1       *│  table_info  │1       *│  column_info    │
│ (业务域表)  │─────────│   (表信息)    │─────────│   (字段信息)     │
└─────────────┘         └──────────────┘         └─────────────────┘
       │
       │ 1
       │
       │ *
┌─────────────────┐         ┌──────────────────────┐
│domain_relation  │         │reconciliation_config │
│  (域关系表)      │         │   (核对配置表)        │
└─────────────────┘         └──────────────────────┘
                                    │
                                    │ 1
                                    │
                                    │ *
                    ┌───────────────────────────────┐
                    │ reconciliation_table          │
                    │   (核对涉及的表)               │
                    └───────────────────────────────┘
                                    │
                                    │ 1
                                    │
                                    │ *
                    ┌───────────────────────────────┐
                    │reconciliation_field_mapping   │
                    │   (核对字段映射)               │
                    └───────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│                    reconciliation_sql                        │
│                      (生成的SQL)                             │
└─────────────────────────────────────────────────────────────┘
```

## 表结构定义

### 1. domain - 业务域表

```sql
CREATE TABLE domain (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '域名称',
    description VARCHAR(500) COMMENT '域描述',
    parent_id BIGINT DEFAULT NULL COMMENT '父域ID，NULL表示顶级域',
    position_x INT DEFAULT 0 COMMENT '画布X坐标',
    position_y INT DEFAULT 0 COMMENT '画布Y坐标',
    created_by VARCHAR(50) COMMENT '创建人',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_parent_id (parent_id),
    UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务域表';
```

### 2. domain_relation - 域关系表

```sql
CREATE TABLE domain_relation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    source_domain_id BIGINT NOT NULL COMMENT '源域ID',
    target_domain_id BIGINT NOT NULL COMMENT '目标域ID',
    created_by VARCHAR(50) COMMENT '创建人',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_source (source_domain_id),
    INDEX idx_target (target_domain_id),
    UNIQUE KEY uk_relation (source_domain_id, target_domain_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='域关系表';
```

### 3. table_info - 表信息表

```sql
CREATE TABLE table_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    domain_id BIGINT NOT NULL COMMENT '所属域ID',
    table_name VARCHAR(100) NOT NULL COMMENT '表名',
    table_comment VARCHAR(500) COMMENT '表注释',
    ddl_text TEXT COMMENT '原始DDL语句',
    database_name VARCHAR(100) COMMENT 'Hive数据库名',
    created_by VARCHAR(50) COMMENT '创建人',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_domain_id (domain_id),
    UNIQUE KEY uk_domain_table (domain_id, table_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='表信息表';
```

### 4. column_info - 字段信息表

```sql
CREATE TABLE column_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    table_id BIGINT NOT NULL COMMENT '所属表ID',
    column_name VARCHAR(100) NOT NULL COMMENT '字段名',
    column_type VARCHAR(50) COMMENT '字段类型',
    column_comment VARCHAR(500) COMMENT '字段注释',
    is_partition TINYINT DEFAULT 0 COMMENT '是否分区字段：0否1是',
    is_primary TINYINT DEFAULT 0 COMMENT '是否主键：0否1是',
    is_required TINYINT DEFAULT 0 COMMENT '是否必填：0否1是',
    sort_order INT DEFAULT 0 COMMENT '字段顺序',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_table_id (table_id),
    UNIQUE KEY uk_table_column (table_id, column_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字段信息表';
```

### 5. reconciliation_config - 核对配置表

```sql
CREATE TABLE reconciliation_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name VARCHAR(200) NOT NULL COMMENT '核对场景名称',
    description TEXT COMMENT '业务场景描述',
    check_type VARCHAR(50) COMMENT '核对类型：EQUAL,RANGE,COUNT,COMPLETENESS，逗号分隔',
    check_mode VARCHAR(20) DEFAULT 'INCREMENTAL' COMMENT '核对方式：INCREMENTAL增量,FULL全量',
    time_field VARCHAR(100) COMMENT '增量时间字段名',
    group_by_fields TEXT COMMENT '核对维度字段，逗号分隔',
    tolerance DECIMAL(10,4) COMMENT '容差范围',
    filter_conditions TEXT COMMENT '自定义过滤条件',
    partition_filter TEXT COMMENT '分区过滤条件',
    join_type VARCHAR(20) DEFAULT 'INNER' COMMENT 'JOIN类型：INNER,LEFT,FULL',
    created_by VARCHAR(50) COMMENT '创建人',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_created_time (created_time),
    INDEX idx_created_by (created_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核对配置表';
```

### 6. reconciliation_table - 核对涉及的表

```sql
CREATE TABLE reconciliation_table (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_id BIGINT NOT NULL COMMENT '核对配置ID',
    table_id BIGINT NOT NULL COMMENT '表ID',
    table_role VARCHAR(20) COMMENT '表角色：SOURCE源表,TARGET目标表',
    table_alias VARCHAR(50) COMMENT '表别名，如src,tgt',
    sort_order INT DEFAULT 0 COMMENT '顺序',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_config_id (config_id),
    INDEX idx_table_id (table_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核对涉及的表';
```

### 7. reconciliation_field_mapping - 核对字段映射

```sql
CREATE TABLE reconciliation_field_mapping (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_id BIGINT NOT NULL COMMENT '核对配置ID',
    source_table_id BIGINT COMMENT '源表ID',
    source_field_id BIGINT COMMENT '源字段ID',
    target_table_id BIGINT COMMENT '目标表ID',
    target_field_id BIGINT COMMENT '目标字段ID',
    mapping_type VARCHAR(50) COMMENT '映射类型：KEY关联键,VALUE核对值,TIME时间,DIMENSION维度',
    sort_order INT DEFAULT 0 COMMENT '顺序',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_config_id (config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核对字段映射关系';
```

### 8. reconciliation_sql - 生成的SQL

```sql
CREATE TABLE reconciliation_sql (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_id BIGINT NOT NULL COMMENT '关联核对配置ID',
    sql_content LONGTEXT NOT NULL COMMENT '生成的SQL内容',
    sql_version INT DEFAULT 1 COMMENT 'SQL版本号',
    generated_by VARCHAR(50) COMMENT '生成人',
    generated_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    INDEX idx_config_id (config_id),
    INDEX idx_generated_time (generated_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='已生成的核对SQL';
```

### 9. ai_conversation - AI对话历史（可选）

```sql
CREATE TABLE ai_conversation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_id BIGINT COMMENT '关联核对配置ID（可为空，未保存的配置）',
    conversation_id VARCHAR(64) NOT NULL COMMENT '会话ID',
    role VARCHAR(20) NOT NULL COMMENT '角色：user/assistant',
    content TEXT NOT NULL COMMENT '消息内容',
    sql_snapshot LONGTEXT COMMENT 'AI生成的SQL快照（role=assistant时有值）',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_conversation_id (conversation_id),
    INDEX idx_config_id (config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI对话历史';
```

## 索引设计

| 表名 | 索引名 | 字段 | 类型 | 说明 |
|------|--------|------|------|------|
| domain | idx_parent_id | parent_id | 普通索引 | 查询子域 |
| domain | uk_name | name | 唯一索引 | 域名唯一 |
| domain_relation | idx_source | source_domain_id | 普通索引 | 查询下游 |
| domain_relation | idx_target | target_domain_id | 普通索引 | 查询上游 |
| domain_relation | uk_relation | source_domain_id, target_domain_id | 唯一索引 | 避免重复连线 |
| table_info | idx_domain_id | domain_id | 普通索引 | 查询域下的表 |
| table_info | uk_domain_table | domain_id, table_name | 唯一索引 | 域内表名唯一 |
| column_info | idx_table_id | table_id | 普通索引 | 查询表字段 |
| column_info | uk_table_column | table_id, column_name | 唯一索引 | 表内字段唯一 |
| reconciliation_config | idx_created_time | created_time | 普通索引 | 按时间排序 |
| reconciliation_config | idx_created_by | created_by | 普通索引 | 按创建人查询 |
| reconciliation_sql | idx_config_id | config_id | 普通索引 | 查询配置的SQL |
