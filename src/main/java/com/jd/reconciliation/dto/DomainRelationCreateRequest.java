package com.jd.reconciliation.dto;

import javax.validation.constraints.NotNull;

/**
 * 域关系创建请求DTO
 *
 * @author reconciliation-platform
 */
public class DomainRelationCreateRequest {

    /**
     * 源域ID
     */
    @NotNull(message = "源域ID不能为空")
    private Long sourceDomainId;

    /**
     * 目标域ID
     */
    @NotNull(message = "目标域ID不能为空")
    private Long targetDomainId;

    /**
     * 源端连接点方向（top/right/bottom/left）
     */
    private String sourceHandle;

    /**
     * 目标端连接点方向（top/right/bottom/left）
     */
    private String targetHandle;

    /**
     * 关系方向（forward/reverse/bidirectional）
     */
    private String relationDirection;

    // Getters and Setters

    public Long getSourceDomainId() {
        return sourceDomainId;
    }

    public void setSourceDomainId(Long sourceDomainId) {
        this.sourceDomainId = sourceDomainId;
    }

    public Long getTargetDomainId() {
        return targetDomainId;
    }

    public void setTargetDomainId(Long targetDomainId) {
        this.targetDomainId = targetDomainId;
    }

    public String getSourceHandle() {
        return sourceHandle;
    }

    public void setSourceHandle(String sourceHandle) {
        this.sourceHandle = sourceHandle;
    }

    public String getTargetHandle() {
        return targetHandle;
    }

    public void setTargetHandle(String targetHandle) {
        this.targetHandle = targetHandle;
    }

    public String getRelationDirection() {
        return relationDirection;
    }

    public void setRelationDirection(String relationDirection) {
        this.relationDirection = relationDirection;
    }
}
