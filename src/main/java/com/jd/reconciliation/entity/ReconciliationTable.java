package com.jd.reconciliation.entity;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 核对涉及的表实体
 *
 * @author reconciliation-platform
 */
@TableName("reconciliation_table")
public class ReconciliationTable implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 核对配置ID
     */
    private Long configId;

    /**
     * 表ID
     */
    private Long tableId;

    /**
     * 表角色：SOURCE源表,TARGET目标表
     */
    private String tableRole;

    /**
     * 表别名，如src,tgt
     */
    private String tableAlias;

    /**
     * 顺序
     */
    private Integer sortOrder;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    /**
     * 表名（非持久化字段，用于查询结果返回）
     */
    @TableField(exist = false)
    private String tableName;

    /**
     * 表注释（非持久化字段）
     */
    @TableField(exist = false)
    private String tableComment;

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getConfigId() {
        return configId;
    }

    public void setConfigId(Long configId) {
        this.configId = configId;
    }

    public Long getTableId() {
        return tableId;
    }

    public void setTableId(Long tableId) {
        this.tableId = tableId;
    }

    public String getTableRole() {
        return tableRole;
    }

    public void setTableRole(String tableRole) {
        this.tableRole = tableRole;
    }

    public String getTableAlias() {
        return tableAlias;
    }

    public void setTableAlias(String tableAlias) {
        this.tableAlias = tableAlias;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public LocalDateTime getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(LocalDateTime createdTime) {
        this.createdTime = createdTime;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getTableComment() {
        return tableComment;
    }

    public void setTableComment(String tableComment) {
        this.tableComment = tableComment;
    }
}
