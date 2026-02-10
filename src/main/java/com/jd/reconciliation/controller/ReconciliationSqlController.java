package com.jd.reconciliation.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jd.reconciliation.common.Result;
import com.jd.reconciliation.dto.CopySqlRequest;
import com.jd.reconciliation.dto.SaveSqlRequest;
import com.jd.reconciliation.entity.ReconciliationSql;
import com.jd.reconciliation.service.ReconciliationSqlService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Map;

/**
 * 核对SQL管理控制器
 *
 * @author reconciliation-platform
 */
@Validated
@RestController
@RequestMapping("/reconciliation/sqls")
public class ReconciliationSqlController {

    private final ReconciliationSqlService sqlService;

    public ReconciliationSqlController(ReconciliationSqlService sqlService) {
        this.sqlService = sqlService;
    }

    /**
     * 保存生成的SQL
     */
    @PostMapping
    public Result<ReconciliationSql> save(@Valid @RequestBody SaveSqlRequest request) {
        try {
            ReconciliationSql sql = sqlService.saveSql(
                    request.getConfigId(),
                    request.getSqlContent(),
                    "system"
            );
            return Result.ok(sql);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 获取SQL列表
     */
    @GetMapping
    public Result<IPage<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        IPage<Map<String, Object>> result = sqlService.pageList(page, size, keyword);
        return Result.ok(result);
    }

    /**
     * 获取SQL详情
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getById(@PathVariable Long id) {
        try {
            Map<String, Object> detail = sqlService.getDetailById(id);
            return Result.ok(detail);
        } catch (IllegalArgumentException e) {
            return Result.notFound(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 复制SQL配置
     */
    @PostMapping("/{id}/copy")
    public Result<ReconciliationSql> copy(
            @PathVariable Long id,
            @Valid @RequestBody CopySqlRequest request) {
        try {
            ReconciliationSql sql = sqlService.copySql(id, request.getName(), "system");
            return Result.ok(sql);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 删除SQL
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            sqlService.deleteSql(id);
            return Result.ok();
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }
}
