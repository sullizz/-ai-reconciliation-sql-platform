package com.jd.reconciliation.entity;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 核对字段映射实体
 *
 * @author reconciliation-platform
 */
@TableName("reconciliation_field_mapping")
public class ReconciliationFieldMapping implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 核对配置ID
     */
    private Long configId;

    /**
     * 源表ID
     */
    private Long sourceTableId;

    /**
     * 源字段ID
     */
    private Long sourceFieldId;

    /**
     * 目标表ID
     */
    private Long targetTableId;

    /**
     * 目标字段ID
     */
    private Long targetFieldId;

    /**
     * 映射类型：KEY关联键,VALUE核对值,TIME时间,DIMENSION维度
     */
    private String mappingType;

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
     * 源字段名（非持久化字段）
     */
    @TableField(exist = false)
    private String sourceFieldName;

    /**
     * 目标字段名（非持久化字段）
     */
    @TableField(exist = false)
    private String targetFieldName;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getConfigId() { return configId; }
    public void setConfigId(Long configId) { this.configId = configId; }

    public Long getSourceTableId() { return sourceTableId; }
    public void setSourceTableId(Long sourceTableId) { this.sourceTableId = sourceTableId; }

    public Long getSourceFieldId() { return sourceFieldId; }
    public void setSourceFieldId(Long sourceFieldId) { this.sourceFieldId = sourceFieldId; }

    public Long getTargetTableId() { return targetTableId; }
    public void setTargetTableId(Long targetTableId) { this.targetTableId = targetTableId; }

    public Long getTargetFieldId() { return targetFieldId; }
    public void setTargetFieldId(Long targetFieldId) { this.targetFieldId = targetFieldId; }

    public String getMappingType() { return mappingType; }
    public void setMappingType(String mappingType) { this.mappingType = mappingType; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public LocalDateTime getCreatedTime() { return createdTime; }
    public void setCreatedTime(LocalDateTime createdTime) { this.createdTime = createdTime; }

    public String getSourceFieldName() { return sourceFieldName; }
    public void setSourceFieldName(String sourceFieldName) { this.sourceFieldName = sourceFieldName; }

    public String getTargetFieldName() { return targetFieldName; }
    public void setTargetFieldName(String targetFieldName) { this.targetFieldName = targetFieldName; }
}
