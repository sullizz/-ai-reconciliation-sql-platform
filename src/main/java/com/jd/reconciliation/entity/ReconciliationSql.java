package com.jd.reconciliation.entity;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 生成的核对SQL实体
 *
 * @author reconciliation-platform
 */
@TableName("reconciliation_sql")
public class ReconciliationSql implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联核对配置ID
     */
    private Long configId;

    /**
     * 生成的SQL内容
     */
    private String sqlContent;

    /**
     * SQL版本号
     */
    private Integer sqlVersion;

    /**
     * 生成人
     */
    private String generatedBy;

    /**
     * 生成时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime generatedTime;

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

    public String getSqlContent() {
        return sqlContent;
    }

    public void setSqlContent(String sqlContent) {
        this.sqlContent = sqlContent;
    }

    public Integer getSqlVersion() {
        return sqlVersion;
    }

    public void setSqlVersion(Integer sqlVersion) {
        this.sqlVersion = sqlVersion;
    }

    public String getGeneratedBy() {
        return generatedBy;
    }

    public void setGeneratedBy(String generatedBy) {
        this.generatedBy = generatedBy;
    }

    public LocalDateTime getGeneratedTime() {
        return generatedTime;
    }

    public void setGeneratedTime(LocalDateTime generatedTime) {
        this.generatedTime = generatedTime;
    }
}
