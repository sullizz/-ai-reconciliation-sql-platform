package com.jd.reconciliation.dto;

import javax.validation.constraints.NotBlank;

/**
 * 生成SQL请求DTO
 *
 * @author reconciliation-platform
 */
public class GenerateSqlRequest {

    /**
     * 核对配置ID
     */
    private Long configId;

    /**
     * 用户描述的业务场景
     */
    @NotBlank(message = "业务场景描述不能为空")
    private String userDescription;

    // Getters and Setters

    public Long getConfigId() {
        return configId;
    }

    public void setConfigId(Long configId) {
        this.configId = configId;
    }

    public String getUserDescription() {
        return userDescription;
    }

    public void setUserDescription(String userDescription) {
        this.userDescription = userDescription;
    }
}
