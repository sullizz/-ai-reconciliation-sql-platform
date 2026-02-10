package com.jd.reconciliation.dto;

import javax.validation.constraints.NotBlank;

/**
 * 复制SQL请求DTO
 *
 * @author reconciliation-platform
 */
public class CopySqlRequest {

    /**
     * 新的场景名称
     */
    @NotBlank(message = "场景名称不能为空")
    private String name;

    // Getters and Setters

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
