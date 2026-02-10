-- H2数据库初始化脚本

-- 1. 业务域表
CREATE TABLE IF NOT EXISTS domain (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    parent_id BIGINT,
    position_x INT DEFAULT 0,
    position_y INT DEFAULT 0,
    created_by VARCHAR(50),
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. 域关系表
CREATE TABLE IF NOT EXISTS domain_relation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_domain_id BIGINT NOT NULL,
    target_domain_id BIGINT NOT NULL,
    source_handle VARCHAR(20),
    target_handle VARCHAR(20),
    relation_direction VARCHAR(20),
    created_by VARCHAR(50),
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. 表信息表
CREATE TABLE IF NOT EXISTS table_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    domain_id BIGINT NOT NULL,
    table_name VARCHAR(100) NOT NULL,
    table_comment VARCHAR(500),
    ddl_text TEXT,
    database_name VARCHAR(100),
    created_by VARCHAR(50),
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 4. 字段信息表
CREATE TABLE IF NOT EXISTS column_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    table_id BIGINT NOT NULL,
    column_name VARCHAR(100) NOT NULL,
    column_type VARCHAR(50),
    column_comment VARCHAR(500),
    is_partition INT DEFAULT 0,
    is_primary INT DEFAULT 0,
    is_required INT DEFAULT 0,
    sort_order INT DEFAULT 0,
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 5. 核对配置表
CREATE TABLE IF NOT EXISTS reconciliation_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    check_type VARCHAR(50),
    check_mode VARCHAR(20) DEFAULT 'INCREMENTAL',
    time_field VARCHAR(100),
    group_by_fields TEXT,
    tolerance DECIMAL(10,4),
    filter_conditions TEXT,
    partition_filter TEXT,
    join_type VARCHAR(20) DEFAULT 'INNER',
    created_by VARCHAR(50),
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 6. 核对涉及的表
CREATE TABLE IF NOT EXISTS reconciliation_table (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_id BIGINT NOT NULL,
    table_id BIGINT NOT NULL,
    table_role VARCHAR(20),
    table_alias VARCHAR(50),
    sort_order INT DEFAULT 0,
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 7. 核对字段映射
CREATE TABLE IF NOT EXISTS reconciliation_field_mapping (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_id BIGINT NOT NULL,
    source_table_id BIGINT,
    source_field_id BIGINT NOT NULL,
    target_table_id BIGINT,
    target_field_id BIGINT NOT NULL,
    mapping_type VARCHAR(50),
    sort_order INT DEFAULT 0,
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 8. 生成的核对SQL
CREATE TABLE IF NOT EXISTS reconciliation_sql (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_id BIGINT NOT NULL,
    sql_content CLOB NOT NULL,
    sql_version INT DEFAULT 1,
    generated_by VARCHAR(50),
    generated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
