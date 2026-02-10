package com.jd.reconciliation.dto;

import javax.validation.constraints.NotBlank;

/**
 * DDL解析请求DTO
 *
 * @author reconciliation-platform
 */
public class DDLParseRequest {

    /**
     * DDL语句
     */
    @NotBlank(message = "DDL语句不能为空")
    private String ddlText;

    // Getters and Setters

    public String getDdlText() {
        return ddlText;
    }

    public void setDdlText(String ddlText) {
        this.ddlText = ddlText;
    }
}
