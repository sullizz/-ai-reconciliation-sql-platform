package com.jd.reconciliation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jd.reconciliation.entity.ReconciliationConfig;
import com.jd.reconciliation.entity.ReconciliationSql;
import com.jd.reconciliation.entity.ReconciliationTable;
import com.jd.reconciliation.entity.TableInfo;
import com.jd.reconciliation.mapper.ReconciliationConfigMapper;
import com.jd.reconciliation.mapper.ReconciliationFieldMappingMapper;
import com.jd.reconciliation.mapper.ReconciliationSqlMapper;
import com.jd.reconciliation.mapper.ReconciliationTableMapper;
import com.jd.reconciliation.mapper.TableInfoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 核对SQL管理服务
 *
 * @author reconciliation-platform
 */
@Service
public class ReconciliationSqlService extends ServiceImpl<ReconciliationSqlMapper, ReconciliationSql> {

    private final ReconciliationConfigMapper configMapper;
    private final ReconciliationTableMapper reconciliationTableMapper;
    private final ReconciliationFieldMappingMapper fieldMappingMapper;
    private final TableInfoMapper tableInfoMapper;

    public ReconciliationSqlService(ReconciliationConfigMapper configMapper,
                                    ReconciliationTableMapper reconciliationTableMapper,
                                    ReconciliationFieldMappingMapper fieldMappingMapper,
                                    TableInfoMapper tableInfoMapper) {
        this.configMapper = configMapper;
        this.reconciliationTableMapper = reconciliationTableMapper;
        this.fieldMappingMapper = fieldMappingMapper;
        this.tableInfoMapper = tableInfoMapper;
    }

    /**
     * 保存生成的SQL
     */
    @Transactional(rollbackFor = Exception.class)
    public ReconciliationSql saveSql(Long configId, String sqlContent, String userName) {
        // 检查配置是否存在
        ReconciliationConfig config = configMapper.selectById(configId);
        if (config == null) {
            throw new IllegalArgumentException("核对配置不存在");
        }

        // 检查是否已有SQL
        LambdaQueryWrapper<ReconciliationSql> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ReconciliationSql::getConfigId, configId);
        wrapper.orderByDesc(ReconciliationSql::getSqlVersion);
        wrapper.last("LIMIT 1");
        ReconciliationSql lastSql = baseMapper.selectOne(wrapper);

        int version = (lastSql != null) ? lastSql.getSqlVersion() + 1 : 1;

        // 创建SQL记录
        ReconciliationSql sql = new ReconciliationSql();
        sql.setConfigId(configId);
        sql.setSqlContent(sqlContent);
        sql.setSqlVersion(version);
        sql.setGeneratedBy(userName);
        baseMapper.insert(sql);

        return sql;
    }

    /**
     * 获取SQL详情（包含配置信息）
     */
    public Map<String, Object> getDetailById(Long id) {
        Map<String, Object> result = new HashMap<>();

        // 获取SQL
        ReconciliationSql sql = baseMapper.selectById(id);
        if (sql == null) {
            throw new IllegalArgumentException("SQL记录不存在");
        }
        result.put("sql", sql);

        // 获取配置
        ReconciliationConfig config = configMapper.selectById(sql.getConfigId());
        if (config != null) {
            result.put("config", config);

            // 获取涉及的表
            List<ReconciliationTable> tables = reconciliationTableMapper.selectList(
                    new LambdaQueryWrapper<ReconciliationTable>()
                            .eq(ReconciliationTable::getConfigId, sql.getConfigId())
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
            List<com.jd.reconciliation.entity.ReconciliationFieldMapping> mappings =
                    fieldMappingMapper.selectByConfigIdWithFieldNames(sql.getConfigId());
            result.put("fieldMappings", mappings);
        }

        return result;
    }

    /**
     * 分页查询SQL列表
     */
    public IPage<Map<String, Object>> pageList(int page, int size, String keyword) {
        Page<ReconciliationSql> pageParam = new Page<>(page, size);

        Set<Long> matchedConfigIds = null;
        if (keyword != null && !keyword.trim().isEmpty()) {
            String keywordText = keyword.trim();
            List<ReconciliationConfig> matchedConfigs = configMapper.selectList(
                    new LambdaQueryWrapper<ReconciliationConfig>()
                            .like(ReconciliationConfig::getName, keywordText)
                            .or()
                            .like(ReconciliationConfig::getDescription, keywordText)
            );

            matchedConfigIds = matchedConfigs.stream()
                    .map(ReconciliationConfig::getId)
                    .collect(Collectors.toSet());

            if (matchedConfigIds.isEmpty()) {
                IPage<Map<String, Object>> emptyResult = new Page<>(page, size, 0);
                emptyResult.setRecords(Collections.emptyList());
                return emptyResult;
            }
        }

        LambdaQueryWrapper<ReconciliationSql> sqlWrapper = new LambdaQueryWrapper<>();
        if (matchedConfigIds != null) {
            sqlWrapper.in(ReconciliationSql::getConfigId, matchedConfigIds);
        }
        sqlWrapper.orderByDesc(ReconciliationSql::getGeneratedTime);

        IPage<ReconciliationSql> sqlPage = baseMapper.selectPage(pageParam,
                sqlWrapper);

        // 转换为带配置信息的列表
        IPage<Map<String, Object>> result = new Page<>(page, size, sqlPage.getTotal());
        List<Map<String, Object>> records = new ArrayList<>();

        for (ReconciliationSql sql : sqlPage.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", sql.getId());
            item.put("sqlVersion", sql.getSqlVersion());
            item.put("generatedBy", sql.getGeneratedBy());
            item.put("generatedTime", sql.getGeneratedTime());

            // 加载配置信息
            ReconciliationConfig config = configMapper.selectById(sql.getConfigId());
            if (config != null) {
                item.put("name", config.getName());
                item.put("description", config.getDescription());
                item.put("checkType", config.getCheckType());
                item.put("checkMode", config.getCheckMode());

                // 加载涉及的表
                List<ReconciliationTable> tables = reconciliationTableMapper.selectList(
                        new LambdaQueryWrapper<ReconciliationTable>()
                                .eq(ReconciliationTable::getConfigId, sql.getConfigId())
                );

                List<String> sourceTables = tables.stream()
                        .filter(t -> "SOURCE".equals(t.getTableRole()))
                        .map(t -> {
                            TableInfo ti = tableInfoMapper.selectById(t.getTableId());
                            return ti != null ? ti.getTableName() : "";
                        })
                        .collect(Collectors.toList());

                List<String> targetTables = tables.stream()
                        .filter(t -> "TARGET".equals(t.getTableRole()))
                        .map(t -> {
                            TableInfo ti = tableInfoMapper.selectById(t.getTableId());
                            return ti != null ? ti.getTableName() : "";
                        })
                        .collect(Collectors.toList());

                item.put("sourceTables", sourceTables);
                item.put("targetTables", targetTables);
            }

            records.add(item);
        }

        result.setRecords(records);
        return result;
    }

    /**
     * 复制SQL配置
     */
    @Transactional(rollbackFor = Exception.class)
    public ReconciliationSql copySql(Long id, String newName, String userName) {
        // 获取原SQL
        ReconciliationSql originalSql = baseMapper.selectById(id);
        if (originalSql == null) {
            throw new IllegalArgumentException("SQL记录不存在");
        }

        // 获取原配置
        ReconciliationConfig originalConfig = configMapper.selectById(originalSql.getConfigId());
        if (originalConfig == null) {
            throw new IllegalArgumentException("核对配置不存在");
        }

        // 复制配置
        ReconciliationConfig newConfig = new ReconciliationConfig();
        newConfig.setName(newName);
        newConfig.setDescription(originalConfig.getDescription());
        newConfig.setCheckType(originalConfig.getCheckType());
        newConfig.setCheckMode(originalConfig.getCheckMode());
        newConfig.setTimeField(originalConfig.getTimeField());
        newConfig.setGroupByFields(originalConfig.getGroupByFields());
        newConfig.setTolerance(originalConfig.getTolerance());
        newConfig.setFilterConditions(originalConfig.getFilterConditions());
        newConfig.setPartitionFilter(originalConfig.getPartitionFilter());
        newConfig.setJoinType(originalConfig.getJoinType());
        newConfig.setCreatedBy(userName);
        configMapper.insert(newConfig);

        // 复制表关系
        List<ReconciliationTable> tables = reconciliationTableMapper.selectList(
                new LambdaQueryWrapper<ReconciliationTable>()
                        .eq(ReconciliationTable::getConfigId, originalSql.getConfigId())
        );

        for (ReconciliationTable rt : tables) {
            ReconciliationTable newRt = new ReconciliationTable();
            newRt.setConfigId(newConfig.getId());
            newRt.setTableId(rt.getTableId());
            newRt.setTableRole(rt.getTableRole());
            newRt.setTableAlias(rt.getTableAlias());
            newRt.setSortOrder(rt.getSortOrder());
            reconciliationTableMapper.insert(newRt);
        }

        // 复制字段映射
        List<com.jd.reconciliation.entity.ReconciliationFieldMapping> mappings =
                fieldMappingMapper.selectByConfigIdWithFieldNames(originalSql.getConfigId());

        for (com.jd.reconciliation.entity.ReconciliationFieldMapping mapping : mappings) {
            com.jd.reconciliation.entity.ReconciliationFieldMapping newMapping =
                    new com.jd.reconciliation.entity.ReconciliationFieldMapping();
            newMapping.setConfigId(newConfig.getId());
            newMapping.setSourceTableId(mapping.getSourceTableId());
            newMapping.setSourceFieldId(mapping.getSourceFieldId());
            newMapping.setTargetTableId(mapping.getTargetTableId());
            newMapping.setTargetFieldId(mapping.getTargetFieldId());
            newMapping.setMappingType(mapping.getMappingType());
            newMapping.setSortOrder(mapping.getSortOrder());
            fieldMappingMapper.insert(newMapping);
        }

        // 复制SQL
        ReconciliationSql newSql = new ReconciliationSql();
        newSql.setConfigId(newConfig.getId());
        newSql.setSqlContent(originalSql.getSqlContent());
        newSql.setSqlVersion(1);
        newSql.setGeneratedBy(userName);
        baseMapper.insert(newSql);

        return newSql;
    }

    /**
     * 删除SQL
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteSql(Long id) {
        baseMapper.deleteById(id);
    }
}
