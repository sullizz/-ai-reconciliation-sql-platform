-- AI辅助Hive表核对SQL生成平台 - 数据库初始化脚本

-- 创建数据库
CREATE DATABASE IF NOT EXISTS reconciliation_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE reconciliation_platform;

-- 1. 业务域表
DROP TABLE IF EXISTS `domain`;
CREATE TABLE `domain` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `name` VARCHAR(100) NOT NULL COMMENT '域名称',
    `description` VARCHAR(500) COMMENT '域描述',
    `parent_id` BIGINT DEFAULT NULL COMMENT '父域ID，NULL表示顶级域',
    `position_x` INT DEFAULT 0 COMMENT '画布X坐标',
    `position_y` INT DEFAULT 0 COMMENT '画布Y坐标',
    `created_by` VARCHAR(50) COMMENT '创建人',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_parent_id` (`parent_id`),
    UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务域表';

-- 2. 域关系表
DROP TABLE IF EXISTS `domain_relation`;
CREATE TABLE `domain_relation` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `source_domain_id` BIGINT NOT NULL COMMENT '源域ID',
    `target_domain_id` BIGINT NOT NULL COMMENT '目标域ID',
    `source_handle` VARCHAR(20) COMMENT '源端连接点',
    `target_handle` VARCHAR(20) COMMENT '目标端连接点',
    `relation_direction` VARCHAR(20) COMMENT '关系方向',
    `created_by` VARCHAR(50) COMMENT '创建人',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_source` (`source_domain_id`),
    INDEX `idx_target` (`target_domain_id`),
    UNIQUE KEY `uk_relation` (`source_domain_id`, `target_domain_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='域关系表';

-- 3. 表信息表
DROP TABLE IF EXISTS `table_info`;
CREATE TABLE `table_info` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `domain_id` BIGINT NOT NULL COMMENT '所属域ID',
    `table_name` VARCHAR(100) NOT NULL COMMENT '表名',
    `table_comment` VARCHAR(500) COMMENT '表注释',
    `ddl_text` TEXT COMMENT '原始DDL语句',
    `database_name` VARCHAR(100) COMMENT 'Hive数据库名',
    `created_by` VARCHAR(50) COMMENT '创建人',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_domain_id` (`domain_id`),
    UNIQUE KEY `uk_domain_table` (`domain_id`, `table_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='表信息表';

-- 4. 字段信息表
DROP TABLE IF EXISTS `column_info`;
CREATE TABLE `column_info` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `table_id` BIGINT NOT NULL COMMENT '所属表ID',
    `column_name` VARCHAR(100) NOT NULL COMMENT '字段名',
    `column_type` VARCHAR(50) COMMENT '字段类型',
    `column_comment` VARCHAR(500) COMMENT '字段注释',
    `is_partition` TINYINT DEFAULT 0 COMMENT '是否分区字段：0否1是',
    `is_primary` TINYINT DEFAULT 0 COMMENT '是否主键：0否1是',
    `is_required` TINYINT DEFAULT 0 COMMENT '是否必填：0否1是',
    `sort_order` INT DEFAULT 0 COMMENT '字段顺序',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_table_id` (`table_id`),
    UNIQUE KEY `uk_table_column` (`table_id`, `column_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字段信息表';

-- 5. 核对配置表
DROP TABLE IF EXISTS `reconciliation_config`;
CREATE TABLE `reconciliation_config` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `name` VARCHAR(200) NOT NULL COMMENT '核对场景名称',
    `description` TEXT COMMENT '业务场景描述',
    `check_type` VARCHAR(50) COMMENT '核对类型：EQUAL,RANGE,COUNT,COMPLETENESS，逗号分隔',
    `check_mode` VARCHAR(20) DEFAULT 'INCREMENTAL' COMMENT '核对方式：INCREMENTAL增量,FULL全量',
    `time_field` VARCHAR(100) COMMENT '增量时间字段名',
    `group_by_fields` TEXT COMMENT '核对维度字段，逗号分隔',
    `tolerance` DECIMAL(10,4) COMMENT '容差范围',
    `filter_conditions` TEXT COMMENT '自定义过滤条件',
    `partition_filter` TEXT COMMENT '分区过滤条件',
    `join_type` VARCHAR(20) DEFAULT 'INNER' COMMENT 'JOIN类型：INNER,LEFT,FULL',
    `created_by` VARCHAR(50) COMMENT '创建人',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_created_time` (`created_time`),
    INDEX `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核对配置表';

-- 6. 核对涉及的表
DROP TABLE IF EXISTS `reconciliation_table`;
CREATE TABLE `reconciliation_table` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `config_id` BIGINT NOT NULL COMMENT '核对配置ID',
    `table_id` BIGINT NOT NULL COMMENT '表ID',
    `table_role` VARCHAR(20) COMMENT '表角色：SOURCE源表,TARGET目标表',
    `table_alias` VARCHAR(50) COMMENT '表别名，如src,tgt',
    `sort_order` INT DEFAULT 0 COMMENT '顺序',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_config_id` (`config_id`),
    INDEX `idx_table_id` (`table_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核对涉及的表';

-- 7. 核对字段映射
DROP TABLE IF EXISTS `reconciliation_field_mapping`;
CREATE TABLE `reconciliation_field_mapping` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `config_id` BIGINT NOT NULL COMMENT '核对配置ID',
    `source_table_id` BIGINT COMMENT '源表ID',
    `source_field_id` BIGINT COMMENT '源字段ID',
    `target_table_id` BIGINT COMMENT '目标表ID',
    `target_field_id` BIGINT COMMENT '目标字段ID',
    `mapping_type` VARCHAR(50) COMMENT '映射类型：KEY关联键,VALUE核对值,TIME时间,DIMENSION维度',
    `sort_order` INT DEFAULT 0 COMMENT '顺序',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_config_id` (`config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核对字段映射关系';

-- 8. 生成的核对SQL
DROP TABLE IF EXISTS `reconciliation_sql`;
CREATE TABLE `reconciliation_sql` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `config_id` BIGINT NOT NULL COMMENT '关联核对配置ID',
    `sql_content` LONGTEXT NOT NULL COMMENT '生成的SQL内容',
    `sql_version` INT DEFAULT 1 COMMENT 'SQL版本号',
    `generated_by` VARCHAR(50) COMMENT '生成人',
    `generated_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    INDEX `idx_config_id` (`config_id`),
    INDEX `idx_generated_time` (`generated_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='已生成的核对SQL';

-- 9. AI对话历史（可选）
DROP TABLE IF EXISTS `ai_conversation`;
CREATE TABLE `ai_conversation` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `config_id` BIGINT COMMENT '关联核对配置ID（可为空，未保存的配置）',
    `conversation_id` VARCHAR(64) NOT NULL COMMENT '会话ID',
    `role` VARCHAR(20) NOT NULL COMMENT '角色：user/assistant',
    `content` TEXT NOT NULL COMMENT '消息内容',
    `sql_snapshot` LONGTEXT COMMENT 'AI生成的SQL快照（role=assistant时有值）',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_conversation_id` (`conversation_id`),
    INDEX `idx_config_id` (`config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI对话历史';
