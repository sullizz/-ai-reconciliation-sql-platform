package com.jd.reconciliation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jd.reconciliation.dto.*;
import com.jd.reconciliation.entity.*;
import com.jd.reconciliation.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 核对配置服务
 *
 * @author reconciliation-platform
 */
@Service
public class ReconciliationConfigService extends ServiceImpl<ReconciliationConfigMapper, ReconciliationConfig> {

    private static final Set<String> METADATA_FIELD_BLACKLIST = Set.of(
            "start_date",
            "end_date",
            "change_code",
            "source_ip",
            "source_db",
            "source_tb",
            "source_table",
            "source_database",
            "etl_time",
            "etl_date"
    );

    private final ReconciliationTableMapper reconciliationTableMapper;
    private final ReconciliationFieldMappingMapper fieldMappingMapper;
    private final TableInfoMapper tableInfoMapper;
    private final ColumnInfoMapper columnInfoMapper;
    private final AiService aiService;

    public ReconciliationConfigService(ReconciliationTableMapper reconciliationTableMapper,
                                       ReconciliationFieldMappingMapper fieldMappingMapper,
                                       TableInfoMapper tableInfoMapper,
                                       ColumnInfoMapper columnInfoMapper,
                                       AiService aiService) {
        this.reconciliationTableMapper = reconciliationTableMapper;
        this.fieldMappingMapper = fieldMappingMapper;
        this.tableInfoMapper = tableInfoMapper;
        this.columnInfoMapper = columnInfoMapper;
        this.aiService = aiService;
    }

    /**
     * 创建核对配置
     */
    @Transactional(rollbackFor = Exception.class)
    public ReconciliationConfig create(ReconciliationConfig config,
                                       List<ReconciliationTableRequest> tables,
                                       List<FieldMappingRequest> fieldMappings,
                                       String userName) {
        config.setCreatedBy(userName);
        baseMapper.insert(config);

        // 保存涉及的表
        if (tables != null && !tables.isEmpty()) {
            int sortOrder = 1;
            for (ReconciliationTableRequest tableReq : tables) {
                ReconciliationTable rt = new ReconciliationTable();
                rt.setConfigId(config.getId());
                rt.setTableId(tableReq.getTableId());
                rt.setTableRole(tableReq.getTableRole());
                rt.setTableAlias(tableReq.getTableAlias());
                rt.setSortOrder(sortOrder++);
                reconciliationTableMapper.insert(rt);
            }
        }

        // 保存字段映射
        if (fieldMappings != null && !fieldMappings.isEmpty()) {
            int sortOrder = 1;
            for (FieldMappingRequest mappingReq : fieldMappings) {
                ReconciliationFieldMapping mapping = new ReconciliationFieldMapping();
                mapping.setConfigId(config.getId());
                mapping.setSourceTableId(mappingReq.getSourceTableId());
                mapping.setSourceFieldId(mappingReq.getSourceFieldId());
                mapping.setTargetTableId(mappingReq.getTargetTableId());
                mapping.setTargetFieldId(mappingReq.getTargetFieldId());
                mapping.setMappingType(mappingReq.getMappingType());
                mapping.setSortOrder(sortOrder++);
                fieldMappingMapper.insert(mapping);
            }
        }

        return getById(config.getId());
    }

    /**
     * 更新核对配置
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ReconciliationConfig config,
                      List<ReconciliationTableRequest> tables,
                      List<FieldMappingRequest> fieldMappings) {
        ReconciliationConfig existing = baseMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("核对配置不存在");
        }

        // 更新配置
        config.setId(id);
        baseMapper.updateById(config);

        // 删除旧的表关系
        LambdaQueryWrapper<ReconciliationTable> tableWrapper = new LambdaQueryWrapper<>();
        tableWrapper.eq(ReconciliationTable::getConfigId, id);
        reconciliationTableMapper.delete(tableWrapper);

        // 删除旧的字段映射
        LambdaQueryWrapper<ReconciliationFieldMapping> mappingWrapper = new LambdaQueryWrapper<>();
        mappingWrapper.eq(ReconciliationFieldMapping::getConfigId, id);
        fieldMappingMapper.delete(mappingWrapper);

        // 重新创建表关系
        if (tables != null && !tables.isEmpty()) {
            int sortOrder = 1;
            for (ReconciliationTableRequest tableReq : tables) {
                ReconciliationTable rt = new ReconciliationTable();
                rt.setConfigId(id);
                rt.setTableId(tableReq.getTableId());
                rt.setTableRole(tableReq.getTableRole());
                rt.setTableAlias(tableReq.getTableAlias());
                rt.setSortOrder(sortOrder++);
                reconciliationTableMapper.insert(rt);
            }
        }

        // 重新创建字段映射
        if (fieldMappings != null && !fieldMappings.isEmpty()) {
            int sortOrder = 1;
            for (FieldMappingRequest mappingReq : fieldMappings) {
                ReconciliationFieldMapping mapping = new ReconciliationFieldMapping();
                mapping.setConfigId(id);
                mapping.setSourceTableId(mappingReq.getSourceTableId());
                mapping.setSourceFieldId(mappingReq.getSourceFieldId());
                mapping.setTargetTableId(mappingReq.getTargetTableId());
                mapping.setTargetFieldId(mappingReq.getTargetFieldId());
                mapping.setMappingType(mappingReq.getMappingType());
                mapping.setSortOrder(sortOrder++);
                fieldMappingMapper.insert(mapping);
            }
        }
    }

    /**
     * 删除核对配置
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        // 删除表关系
        LambdaQueryWrapper<ReconciliationTable> tableWrapper = new LambdaQueryWrapper<>();
        tableWrapper.eq(ReconciliationTable::getConfigId, id);
        reconciliationTableMapper.delete(tableWrapper);

        // 删除字段映射
        LambdaQueryWrapper<ReconciliationFieldMapping> mappingWrapper = new LambdaQueryWrapper<>();
        mappingWrapper.eq(ReconciliationFieldMapping::getConfigId, id);
        fieldMappingMapper.delete(mappingWrapper);

        // 删除配置
        baseMapper.deleteById(id);
    }

    /**
     * 获取配置详情
     */
    public Map<String, Object> getDetailById(Long id) {
        Map<String, Object> result = new HashMap<>();

        // 获取配置
        ReconciliationConfig config = baseMapper.selectById(id);
        if (config == null) {
            throw new IllegalArgumentException("核对配置不存在");
        }
        result.put("config", config);

        // 获取涉及的表
        List<ReconciliationTable> tables = reconciliationTableMapper.selectList(
                new LambdaQueryWrapper<ReconciliationTable>()
                        .eq(ReconciliationTable::getConfigId, id)
                        .orderByAsc(ReconciliationTable::getSortOrder)
        );

        // 加载表详情
        for (ReconciliationTable rt : tables) {
            TableInfo tableInfo = tableInfoMapper.selectById(rt.getTableId());
            if (tableInfo != null) {
                rt.setTableName(tableInfo.getTableName());
                rt.setTableComment(tableInfo.getTableComment());
            }
        }
        result.put("tables", tables);

        // 获取字段映射
        List<ReconciliationFieldMapping> mappings = fieldMappingMapper.selectByConfigIdWithFieldNames(id);
        result.put("fieldMappings", mappings);

        return result;
    }

    /**
     * AI推荐字段映射
     */
    public List<FieldMappingRecommendation> recommendFieldMappings(Long sourceTableId, Long targetTableId) {
        TableInfo sourceTableInfo = tableInfoMapper.selectById(sourceTableId);
        TableInfo targetTableInfo = tableInfoMapper.selectById(targetTableId);
        if (sourceTableInfo == null || targetTableInfo == null) {
            throw new IllegalArgumentException("源表或目标表不存在");
        }

        List<ColumnInfo> sourceColumns = filterBusinessColumns(columnInfoMapper.selectByTableId(sourceTableId));
        List<ColumnInfo> targetColumns = filterBusinessColumns(columnInfoMapper.selectByTableId(targetTableId));
        if (sourceColumns == null || sourceColumns.isEmpty() || targetColumns == null || targetColumns.isEmpty()) {
            return Collections.emptyList();
        }

        List<AiService.FieldMappingSuggestion> llmSuggestions = aiService.recommendFieldMappingsByLlm(
                sourceTableInfo.getTableName(),
                targetTableInfo.getTableName(),
                sourceColumns,
                targetColumns
        );

        Map<Long, ColumnInfo> sourceFieldMap = sourceColumns.stream()
                .collect(Collectors.toMap(ColumnInfo::getId, column -> column, (left, right) -> left));
        Map<Long, ColumnInfo> targetFieldMap = targetColumns.stream()
                .collect(Collectors.toMap(ColumnInfo::getId, column -> column, (left, right) -> left));

        List<FieldMappingRecommendation> recommendations = new ArrayList<>();
        for (AiService.FieldMappingSuggestion suggestion : llmSuggestions) {
            ColumnInfo sourceColumn = sourceFieldMap.get(suggestion.getSourceFieldId());
            ColumnInfo targetColumn = targetFieldMap.get(suggestion.getTargetFieldId());
            if (sourceColumn == null || targetColumn == null) {
                continue;
            }

            FieldMappingRecommendation recommendation = new FieldMappingRecommendation();
            recommendation.setSourceField(convertToFieldInfo(sourceColumn));
            recommendation.setTargetField(convertToFieldInfo(targetColumn));
            recommendation.setConfidence(suggestion.getConfidence());
            recommendation.setReason(suggestion.getReason());
            recommendation.setRecommendationSource("LLM");
            recommendations.add(recommendation);
        }

        if (!recommendations.isEmpty()) {
            recommendations.sort((a, b) -> Double.compare(
                    Optional.ofNullable(b.getConfidence()).orElse(0D),
                    Optional.ofNullable(a.getConfidence()).orElse(0D)
            ));
            return recommendations.size() > 10 ? recommendations.subList(0, 10) : recommendations;
        }

        // LLM返回为空时，回退到规则推荐
        for (ColumnInfo sourceCol : sourceColumns) {
            for (ColumnInfo targetCol : targetColumns) {
                double score = calculateSimilarity(sourceCol, targetCol);
                if (score > 0.5) {
                    FieldMappingRecommendation recommendation = new FieldMappingRecommendation();
                    recommendation.setSourceField(convertToFieldInfo(sourceCol));
                    recommendation.setTargetField(convertToFieldInfo(targetCol));
                    recommendation.setConfidence(score);
                    recommendation.setReason(getReason(sourceCol, targetCol, score));
                    recommendation.setRecommendationSource("RULE_FALLBACK");
                    recommendations.add(recommendation);
                }
            }
        }

        // 按相似度排序
        recommendations.sort((a, b) -> Double.compare(b.getConfidence(), a.getConfidence()));

        return recommendations.stream().limit(10).collect(Collectors.toList());
    }

    private List<ColumnInfo> filterBusinessColumns(List<ColumnInfo> columns) {
        if (columns == null || columns.isEmpty()) {
            return Collections.emptyList();
        }

        return columns.stream()
                .filter(Objects::nonNull)
                .filter(column -> {
                    String columnName = column.getColumnName();
                    if (columnName == null) {
                        return false;
                    }
                    return !METADATA_FIELD_BLACKLIST.contains(columnName.trim().toLowerCase());
                })
                .collect(Collectors.toList());
    }

    /**
     * 计算字段相似度
     */
    private double calculateSimilarity(ColumnInfo source, ColumnInfo target) {
        double score = 0.0;

        // 字段名相似度
        double nameSimilarity = calculateNameSimilarity(source.getColumnName(), target.getColumnName());
        score += nameSimilarity * 0.6;

        // 类型相同加分
        if (source.getColumnType().equals(target.getColumnType())) {
            score += 0.3;
        }

        // 注释相似度
        if (source.getColumnComment() != null && target.getColumnComment() != null) {
            double commentSimilarity = calculateNameSimilarity(source.getColumnComment(), target.getColumnComment());
            score += commentSimilarity * 0.1;
        }

        return Math.min(score, 1.0);
    }

    /**
     * 计算名称相似度（简单的包含关系判断）
     */
    private double calculateNameSimilarity(String name1, String name2) {
        String n1 = name1.toLowerCase();
        String n2 = name2.toLowerCase();

        if (n1.equals(n2)) {
            return 1.0;
        }

        // 检查包含关系
        if (n1.contains(n2) || n2.contains(n1)) {
            return 0.8;
        }

        // 检查是否有共同前缀/后缀（如 order_id 和 pay_order_id）
        String[] parts1 = n1.split("_");
        String[] parts2 = n2.split("_");

        int commonParts = 0;
        for (String p1 : parts1) {
            for (String p2 : parts2) {
                if (p1.equals(p2)) {
                    commonParts++;
                    break;
                }
            }
        }

        if (commonParts > 0) {
            return 0.5 + (commonParts * 0.1);
        }

        return 0.0;
    }

    /**
     * 获取推荐原因
     */
    private String getReason(ColumnInfo source, ColumnInfo target, double score) {
        if (score >= 0.9) {
            return "字段名完全匹配或高度相似";
        } else if (score >= 0.7) {
            return "字段名部分匹配，类型相同";
        } else if (score >= 0.5) {
            return "字段有共同关键词";
        }
        return "其他";
    }

    /**
     * 转换为字段信息
     */
    private FieldInfo convertToFieldInfo(ColumnInfo column) {
        FieldInfo field = new FieldInfo();
        field.setId(column.getId());
        field.setName(column.getColumnName());
        field.setType(column.getColumnType());
        field.setComment(column.getColumnComment());
        return field;
    }

    /**
     * 验证核对配置
     */
    public Map<String, Object> validateConfig(ReconciliationConfig config,
                                             List<ReconciliationTableRequest> tables,
                                             List<FieldMappingRequest> fieldMappings) {
        Map<String, Object> result = new HashMap<>();
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // 验证表
        if (tables == null || tables.isEmpty()) {
            errors.add("至少需要选择两张表");
        } else if (tables.size() < 2) {
            errors.add("至少需要选择两张表进行核对");
        }

        // 验证字段映射
        if (fieldMappings == null || fieldMappings.isEmpty()) {
            warnings.add("没有配置字段映射关系");
        }

        // 验证增量核对配置
        if ("INCREMENTAL".equals(config.getCheckMode())) {
            if (config.getTimeField() == null || config.getTimeField().isEmpty()) {
                errors.add("增量核对必须配置时间字段");
            }
        }

        // 验证容差
        if ("RANGE".equals(config.getCheckType()) && config.getTolerance() == null) {
            warnings.add("数值范围核对建议配置容差范围");
        }

        result.put("valid", errors.isEmpty());
        result.put("errors", errors);
        result.put("warnings", warnings);

        return result;
    }

    /**
     * 分页查询配置列表
     */
    public IPage<ReconciliationConfig> page(int page, int size, String keyword) {
        Page<ReconciliationConfig> pageParam = new Page<>(page, size);
        return baseMapper.selectPageWithDetail(pageParam, keyword);
    }

    // ========== DTO ==========

    public static class ReconciliationTableRequest {
        private Long tableId;
        private String tableRole;  // SOURCE, TARGET
        private String tableAlias; // src, tgt

        public Long getTableId() { return tableId; }
        public void setTableId(Long tableId) { this.tableId = tableId; }
        public String getTableRole() { return tableRole; }
        public void setTableRole(String tableRole) { this.tableRole = tableRole; }
        public String getTableAlias() { return tableAlias; }
        public void setTableAlias(String tableAlias) { this.tableAlias = tableAlias; }
    }

    public static class FieldMappingRequest {
        private Long sourceTableId;
        private Long sourceFieldId;
        private Long targetTableId;
        private Long targetFieldId;
        private String mappingType;  // KEY, VALUE, TIME, DIMENSION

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
    }

    public static class FieldMappingRecommendation {
        private FieldInfo sourceField;
        private FieldInfo targetField;
        private Double confidence;
        private String reason;
        private String recommendationSource;

        public FieldInfo getSourceField() { return sourceField; }
        public void setSourceField(FieldInfo sourceField) { this.sourceField = sourceField; }
        public FieldInfo getTargetField() { return targetField; }
        public void setTargetField(FieldInfo targetField) { this.targetField = targetField; }
        public Double getConfidence() { return confidence; }
        public void setConfidence(Double confidence) { this.confidence = confidence; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getRecommendationSource() { return recommendationSource; }
        public void setRecommendationSource(String recommendationSource) { this.recommendationSource = recommendationSource; }
    }

    public static class FieldInfo {
        private Long id;
        private String name;
        private String type;
        private String comment;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
    }
}
