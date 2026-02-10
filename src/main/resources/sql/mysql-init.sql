-- MySQL数据库初始化脚本

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. 业务域表
CREATE TABLE IF NOT EXISTS domain (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    name VARCHAR(100) NOT NULL COMMENT '域名称',
    description VARCHAR(500) COMMENT '域描述',
    parent_id BIGINT COMMENT '父域ID',
    position_x INT DEFAULT 0 COMMENT '画布X坐标',
    position_y INT DEFAULT 0 COMMENT '画布Y坐标',
    created_by VARCHAR(50) COMMENT '创建人',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务域表';

-- 2. 域关系表
CREATE TABLE IF NOT EXISTS domain_relation (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    source_domain_id BIGINT NOT NULL COMMENT '源域ID',
    target_domain_id BIGINT NOT NULL COMMENT '目标域ID',
    source_handle VARCHAR(20) COMMENT '源端连接点',
    target_handle VARCHAR(20) COMMENT '目标端连接点',
    relation_direction VARCHAR(20) COMMENT '关系方向',
    created_by VARCHAR(50) COMMENT '创建人',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_source_domain (source_domain_id),
    KEY idx_target_domain (target_domain_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='域关系表';

-- 3. 表信息表
CREATE TABLE IF NOT EXISTS table_info (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    domain_id BIGINT NOT NULL COMMENT '域ID',
    table_name VARCHAR(100) NOT NULL COMMENT '表名',
    table_comment VARCHAR(500) COMMENT '表注释',
    ddl_text TEXT COMMENT 'DDL语句',
    database_name VARCHAR(100) COMMENT '数据库名',
    created_by VARCHAR(50) COMMENT '创建人',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_domain_table (domain_id, table_name),
    KEY idx_domain_id (domain_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='表信息表';

-- 4. 字段信息表
CREATE TABLE IF NOT EXISTS column_info (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    table_id BIGINT NOT NULL COMMENT '表ID',
    column_name VARCHAR(100) NOT NULL COMMENT '字段名',
    column_type VARCHAR(50) COMMENT '字段类型',
    column_comment VARCHAR(500) COMMENT '字段注释',
    is_partition TINYINT DEFAULT 0 COMMENT '是否分区字段',
    is_primary TINYINT DEFAULT 0 COMMENT '是否主键',
    is_required TINYINT DEFAULT 0 COMMENT '是否必填',
    sort_order INT DEFAULT 0 COMMENT '排序',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_table_id (table_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字段信息表';

-- 5. 核对配置表
CREATE TABLE IF NOT EXISTS reconciliation_config (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    name VARCHAR(200) NOT NULL COMMENT '配置名称',
    description TEXT COMMENT '描述',
    check_type VARCHAR(50) COMMENT '核对类型',
    check_mode VARCHAR(20) DEFAULT 'INCREMENTAL' COMMENT '核对方式',
    time_field VARCHAR(100) COMMENT '时间字段',
    group_by_fields TEXT COMMENT '分组字段',
    tolerance DECIMAL(10,4) COMMENT '容差',
    filter_conditions TEXT COMMENT '过滤条件',
    partition_filter TEXT COMMENT '分区过滤',
    join_type VARCHAR(20) DEFAULT 'INNER' COMMENT '连接类型',
    created_by VARCHAR(50) COMMENT '创建人',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核对配置表';

-- 6. 核对涉及的表
CREATE TABLE IF NOT EXISTS reconciliation_table (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    config_id BIGINT NOT NULL COMMENT '配置ID',
    table_id BIGINT NOT NULL COMMENT '表ID',
    table_role VARCHAR(20) COMMENT '表角色',
    table_alias VARCHAR(50) COMMENT '表别名',
    sort_order INT DEFAULT 0 COMMENT '排序',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_config_id (config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核对涉及的表';

-- 7. 核对字段映射
CREATE TABLE IF NOT EXISTS reconciliation_field_mapping (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    config_id BIGINT NOT NULL COMMENT '配置ID',
    source_table_id BIGINT COMMENT '源表ID',
    source_field_id BIGINT NOT NULL COMMENT '源字段ID',
    target_table_id BIGINT COMMENT '目标表ID',
    target_field_id BIGINT NOT NULL COMMENT '目标字段ID',
    mapping_type VARCHAR(50) COMMENT '映射类型',
    sort_order INT DEFAULT 0 COMMENT '排序',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_config_id (config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核对字段映射';

-- 8. 生成的核对SQL
CREATE TABLE IF NOT EXISTS reconciliation_sql (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    config_id BIGINT NOT NULL COMMENT '配置ID',
    sql_content LONGTEXT NOT NULL COMMENT 'SQL内容',
    sql_version INT DEFAULT 1 COMMENT 'SQL版本',
    generated_by VARCHAR(50) COMMENT '生成人',
    generated_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    PRIMARY KEY (id),
    KEY idx_config_id (config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生成的核对SQL';

-- 9. AI对话历史表
CREATE TABLE IF NOT EXISTS ai_conversation (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    conversation_id VARCHAR(64) NOT NULL COMMENT '会话ID（UUID）',
    role VARCHAR(20) NOT NULL COMMENT '角色：user/assistant',
    content TEXT NOT NULL COMMENT '消息内容',
    config_id BIGINT COMMENT '关联核对配置ID',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_conversation_id (conversation_id),
    KEY idx_config_id (config_id),
    KEY idx_created_time (created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI对话历史表';

SET FOREIGN_KEY_CHECKS = 1;
