package com.jd.reconciliation.dto;

import javax.validation.constraints.NotBlank;

/**
 * 保存SQL请求DTO
 *
 * @author reconciliation-platform
 */
public class SaveSqlRequest {

    /**
     * 核对配置ID
     */
    private Long configId;

    /**
     * 核对场景名称（configId为空时使用，创建新配置）
     */
    private String name;

    /**
     * 业务场景描述
     */
    private String description;

    /**
     * 生成的SQL
     */
    @NotBlank(message = "SQL不能为空")
    private String sqlContent;

    // Getters and Setters

    public Long getConfigId() {
        return configId;
    }

    public void setConfigId(Long configId) {
        this.configId = configId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSqlContent() {
        return sqlContent;
    }

    public void setSqlContent(String sqlContent) {
        this.sqlContent = sqlContent;
    }
}
