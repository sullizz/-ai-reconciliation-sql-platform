package com.jd.reconciliation.entity;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 域关系实体
 *
 * @author reconciliation-platform
 */
@TableName("domain_relation")
public class DomainRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 源域ID
     */
    private Long sourceDomainId;

    /**
     * 目标域ID
     */
    private Long targetDomainId;

    /**
     * 源端连接点
     */
    private String sourceHandle;

    /**
     * 目标端连接点
     */
    private String targetHandle;

    /**
     * 关系方向
     */
    private String relationDirection;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(LocalDateTime createdTime) {
        this.createdTime = createdTime;
    }
}
