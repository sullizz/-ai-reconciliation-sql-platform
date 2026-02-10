package com.jd.reconciliation.controller;

import com.jd.reconciliation.common.Result;
import com.jd.reconciliation.dto.DDLParseRequest;
import com.jd.reconciliation.dto.DDLParseResponse;
import com.jd.reconciliation.dto.TableCreateRequest;
import com.jd.reconciliation.entity.TableInfo;
import com.jd.reconciliation.service.TableService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 表管理控制器
 *
 * @author reconciliation-platform
 */
@Validated
@RestController
@RequestMapping("/tables")
public class TableController {

    private final TableService tableService;

    public TableController(TableService tableService) {
        this.tableService = tableService;
    }

    /**
     * 创建表
     */
    @PostMapping
    public Result<TableInfo> create(@Valid @RequestBody TableCreateRequest request) {
        try {
            TableInfo table = tableService.create(request, "system");
            return Result.ok(table);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 获取域下的表列表
     */
    @GetMapping("/by-domain/{domainId}")
    public Result<List<TableInfo>> listByDomainId(@PathVariable Long domainId) {
        List<TableInfo> tables = tableService.listByDomainId(domainId);
        return Result.ok(tables);
    }

    /**
     * 获取表详情
     */
    @GetMapping("/{id}")
    public Result<TableInfo> getById(@PathVariable Long id) {
        try {
            TableInfo table = tableService.getDetailById(id);
            return Result.ok(table);
        } catch (IllegalArgumentException e) {
            return Result.notFound(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 更新表
     */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody TableCreateRequest request) {
        try {
            tableService.update(id, request);
            return Result.ok();
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 删除表
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            tableService.delete(id);
            return Result.ok();
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 解析DDL语句
     */
    @PostMapping("/parse-ddl")
    public Result<DDLParseResponse> parseDDL(@Valid @RequestBody DDLParseRequest request) {
        try {
            DDLParseResponse response = tableService.parseDDL(request);
            return Result.ok(response);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 获取表字段列表
     */
    @GetMapping("/{id}/columns")
    public Result<List<com.jd.reconciliation.entity.ColumnInfo>> getColumns(@PathVariable Long id) {
        // 直接使用tableService.getDetailById
        try {
            TableInfo table = tableService.getDetailById(id);
            return Result.ok(table.getColumns());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }
}
