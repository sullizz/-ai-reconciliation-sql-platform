package com.jd.reconciliation.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jd.reconciliation.common.Result;
import com.jd.reconciliation.dto.*;
import com.jd.reconciliation.entity.ReconciliationConfig;
import com.jd.reconciliation.service.ReconciliationConfigService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 核对配置控制器
 *
 * @author reconciliation-platform
 */
@RestController
@RequestMapping("/reconciliation/configs")
public class ReconciliationConfigController {

    private final ReconciliationConfigService configService;

    public ReconciliationConfigController(ReconciliationConfigService configService) {
        this.configService = configService;
    }

    /**
     * 创建核对配置
     */
    @PostMapping
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> request) {
        try {
            ReconciliationConfig config = mapToConfig(request);
            List<ReconciliationConfigService.ReconciliationTableRequest> tables =
                    mapToTables(request);
            List<ReconciliationConfigService.FieldMappingRequest> mappings =
                    mapToFieldMappings(request);

            ReconciliationConfig created = configService.create(config, tables, mappings, "system");
            return Result.ok(Map.of("id", created.getId()));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 获取配置列表
     */
    @GetMapping
    public Result<IPage<ReconciliationConfig>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        IPage<ReconciliationConfig> result = configService.page(page, size, keyword);
        return Result.ok(result);
    }

    /**
     * 获取配置详情
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getById(@PathVariable Long id) {
        try {
            Map<String, Object> detail = configService.getDetailById(id);
            return Result.ok(detail);
        } catch (IllegalArgumentException e) {
            return Result.notFound(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 更新核对配置
     */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        try {
            ReconciliationConfig config = mapToConfig(request);
            List<ReconciliationConfigService.ReconciliationTableRequest> tables =
                    mapToTables(request);
            List<ReconciliationConfigService.FieldMappingRequest> mappings =
                    mapToFieldMappings(request);

            configService.update(id, config, tables, mappings);
            return Result.ok();
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 删除核对配置
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            configService.delete(id);
            return Result.ok();
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * AI推荐字段映射
     */
    @PostMapping("/field-mapping")
    public Result<List<ReconciliationConfigService.FieldMappingRecommendation>> recommendFieldMappings(
            @RequestBody Map<String, Object> request) {
        try {
            Long sourceTableId = Long.valueOf(request.get("sourceTableId").toString());
            Long targetTableId = Long.valueOf(request.get("targetTableId").toString());

            List<ReconciliationConfigService.FieldMappingRecommendation> recommendations =
                    configService.recommendFieldMappings(sourceTableId, targetTableId);
            return Result.ok(recommendations);
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 验证核对配置
     */
    @PostMapping("/validate")
    public Result<Map<String, Object>> validate(@RequestBody Map<String, Object> request) {
        try {
            ReconciliationConfig config = mapToConfig(request);
            List<ReconciliationConfigService.ReconciliationTableRequest> tables =
                    mapToTables(request);
            List<ReconciliationConfigService.FieldMappingRequest> mappings =
                    mapToFieldMappings(request);

            Map<String, Object> result = configService.validateConfig(config, tables, mappings);
            return Result.ok(result);
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    // 辅助方法
    private ReconciliationConfig mapToConfig(Map<String, Object> request) {
        ReconciliationConfig config = new ReconciliationConfig();
        if (request.containsKey("name")) {
            config.setName((String) request.get("name"));
        }
        if (request.containsKey("description")) {
            config.setDescription((String) request.get("description"));
        }
        if (request.containsKey("checkType")) {
            config.setCheckType((String) request.get("checkType"));
        }
        if (request.containsKey("checkMode")) {
            config.setCheckMode((String) request.get("checkMode"));
        }
        if (request.containsKey("timeField")) {
            config.setTimeField((String) request.get("timeField"));
        }
        if (request.containsKey("groupByFields")) {
            config.setGroupByFields((String) request.get("groupByFields"));
        }
        if (request.containsKey("tolerance")) {
            config.setTolerance(new java.math.BigDecimal(request.get("tolerance").toString()));
        }
        if (request.containsKey("filterConditions")) {
            config.setFilterConditions((String) request.get("filterConditions"));
        }
        if (request.containsKey("partitionFilter")) {
            config.setPartitionFilter((String) request.get("partitionFilter"));
        }
        if (request.containsKey("joinType")) {
            config.setJoinType((String) request.get("joinType"));
        }
        return config;
    }

    @SuppressWarnings("unchecked")
    private List<ReconciliationConfigService.ReconciliationTableRequest> mapToTables(Map<String, Object> request) {
        List<Map<String, Object>> tableList = (List<Map<String, Object>>) request.get("tables");
        if (tableList == null || tableList.isEmpty()) {
            return List.of();
        }

        return tableList.stream().map(t -> {
            ReconciliationConfigService.ReconciliationTableRequest req =
                    new ReconciliationConfigService.ReconciliationTableRequest();
            req.setTableId(Long.valueOf(t.get("tableId").toString()));
            req.setTableRole((String) t.get("tableRole"));
            req.setTableAlias((String) t.get("tableAlias"));
            return req;
        }).toList();
    }

    @SuppressWarnings("unchecked")
    private List<ReconciliationConfigService.FieldMappingRequest> mapToFieldMappings(Map<String, Object> request) {
        List<Map<String, Object>> mappingList = (List<Map<String, Object>>) request.get("fieldMappings");
        if (mappingList == null || mappingList.isEmpty()) {
            return List.of();
        }

        return mappingList.stream().map(m -> {
            ReconciliationConfigService.FieldMappingRequest req =
                    new ReconciliationConfigService.FieldMappingRequest();
            if (m.containsKey("sourceTableId")) {
                req.setSourceTableId(Long.valueOf(m.get("sourceTableId").toString()));
            }
            req.setSourceFieldId(Long.valueOf(m.get("sourceFieldId").toString()));
            if (m.containsKey("targetTableId")) {
                req.setTargetTableId(Long.valueOf(m.get("targetTableId").toString()));
            }
            req.setTargetFieldId(Long.valueOf(m.get("targetFieldId").toString()));
            req.setMappingType((String) m.get("mappingType"));
            return req;
        }).toList();
    }
}
