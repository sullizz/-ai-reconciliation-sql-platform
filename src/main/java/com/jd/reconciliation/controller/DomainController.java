package com.jd.reconciliation.controller;

import com.jd.reconciliation.common.Result;
import com.jd.reconciliation.dto.DomainCreateRequest;
import com.jd.reconciliation.dto.DomainRelationCreateRequest;
import com.jd.reconciliation.dto.LayoutSaveRequest;
import com.jd.reconciliation.entity.Domain;
import com.jd.reconciliation.service.DomainService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 域管理控制器
 *
 * @author reconciliation-platform
 */
@Validated
@RestController
@RequestMapping("/domains")
public class DomainController {

    private final DomainService domainService;

    public DomainController(DomainService domainService) {
        this.domainService = domainService;
    }

    /**
     * 创建域
     */
    @PostMapping
    public Result<Domain> create(@Valid @RequestBody DomainCreateRequest request) {
        try {
            Domain domain = domainService.create(request, "system");
            return Result.ok(domain);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 获取域列表
     */
    @GetMapping
    public Result<List<Domain>> list() {
        List<Domain> domains = domainService.list();
        return Result.ok(domains);
    }

    /**
     * 获取域详情
     */
    @GetMapping("/{id}")
    public Result<Domain> getById(@PathVariable Long id) {
        Domain domain = domainService.getById(id);
        if (domain == null) {
            return Result.notFound("域不存在");
        }
        return Result.ok(domain);
    }

    /**
     * 更新域
     */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody DomainCreateRequest request) {
        try {
            domainService.update(id, request);
            return Result.ok();
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 删除域
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            domainService.delete(id);
            return Result.ok();
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 获取域树结构
     */
    @GetMapping("/tree")
    public Result<List<Domain>> getTree() {
        List<Domain> tree = domainService.getTree();
        return Result.ok(tree);
    }

    /**
     * 创建域关系
     */
    @PostMapping("/relations")
    public Result<Void> createRelation(@Valid @RequestBody DomainRelationCreateRequest request) {
        try {
            domainService.createRelation(request, "system");
            return Result.ok();
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 获取所有域关系
     */
    @GetMapping("/relations")
    public Result<List<com.jd.reconciliation.entity.DomainRelation>> getRelations() {
        try {
            List<com.jd.reconciliation.entity.DomainRelation> relations = domainService.getAllRelations();
            return Result.ok(relations);
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 删除域关系
     */
    @DeleteMapping("/relations/{id}")
    public Result<Void> deleteRelation(@PathVariable Long id) {
        try {
            domainService.deleteRelation(id);
            return Result.ok();
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 保存画布布局
     */
    @PutMapping("/layout")
    public Result<Void> saveLayout(@RequestBody LayoutSaveRequest request) {
        try {
            domainService.saveLayout(request);
            return Result.ok();
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }
}
