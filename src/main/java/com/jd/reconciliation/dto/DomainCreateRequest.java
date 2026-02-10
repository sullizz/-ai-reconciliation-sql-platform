package com.jd.reconciliation.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 域创建请求DTO
 *
 * @author reconciliation-platform
 */
public class DomainCreateRequest {

    /**
     * 域名称
     */
    @NotBlank(message = "域名称不能为空")
    private String name;

    /**
     * 域描述
     */
    private String description;

    /**
     * 父域ID
     */
    private Long parentId;

    /**
     * 画布X坐标
     */
    private Integer positionX;

    /**
     * 画布Y坐标
     */
    private Integer positionY;

    // Getters and Setters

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

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public Integer getPositionX() {
        return positionX;
    }

    public void setPositionX(Integer positionX) {
        this.positionX = positionX;
    }

    public Integer getPositionY() {
        return positionY;
    }

    public void setPositionY(Integer positionY) {
        this.positionY = positionY;
    }
}
