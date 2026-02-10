package com.jd.reconciliation.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 表创建请求DTO
 *
 * @author reconciliation-platform
 */
public class TableCreateRequest {

    /**
     * 所属域ID
     */
    @NotNull(message = "域ID不能为空")
    private Long domainId;

    /**
     * 表名
     */
    private String tableName;

    /**
     * 表注释
     */
    private String tableComment;

    /**
     * DDL语句
     */
    @NotBlank(message = "DDL语句不能为空")
    private String ddlText;

    /**
     * Hive数据库名
     */
    private String databaseName;

    // Getters and Setters

    public Long getDomainId() {
        return domainId;
    }

    public void setDomainId(Long domainId) {
        this.domainId = domainId;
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

    public String getDdlText() {
        return ddlText;
    }

    public void setDdlText(String ddlText) {
        this.ddlText = ddlText;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public void setDatabaseName(String databaseName) {
        this.databaseName = databaseName;
    }
}
