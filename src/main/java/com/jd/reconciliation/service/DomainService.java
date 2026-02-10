package com.jd.reconciliation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jd.reconciliation.dto.DomainCreateRequest;
import com.jd.reconciliation.dto.DomainRelationCreateRequest;
import com.jd.reconciliation.dto.LayoutSaveRequest;
import com.jd.reconciliation.entity.Domain;
import com.jd.reconciliation.entity.DomainRelation;
import com.jd.reconciliation.mapper.DomainMapper;
import com.jd.reconciliation.mapper.DomainRelationMapper;
import com.jd.reconciliation.mapper.TableInfoMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 域管理服务
 *
 * @author reconciliation-platform
 */
@Service
public class DomainService extends ServiceImpl<DomainMapper, Domain> {

    private final DomainRelationMapper domainRelationMapper;
    private final TableInfoMapper tableInfoMapper;

    public DomainService(DomainRelationMapper domainRelationMapper, TableInfoMapper tableInfoMapper) {
        this.domainRelationMapper = domainRelationMapper;
        this.tableInfoMapper = tableInfoMapper;
    }

    /**
     * 创建域
     */
    @Transactional(rollbackFor = Exception.class)
    public Domain create(DomainCreateRequest request, String userName) {
        // 检查名称是否重复
        LambdaQueryWrapper<Domain> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Domain::getName, request.getName());
        if (baseMapper.selectCount(wrapper) > 0) {
            throw new IllegalArgumentException("域名称已存在");
        }

        Domain domain = new Domain();
        BeanUtils.copyProperties(request, domain);
        domain.setCreatedBy(userName);

        // 如果没有提供坐标，智能计算默认坐标
        if (domain.getPositionX() == null || domain.getPositionY() == null) {
            // 获取现有域的最大位置，避免重叠
            List<Domain> existingDomains = baseMapper.selectList(new LambdaQueryWrapper<>());
            int maxX = 100;
            int maxY = 100;

            for (Domain existing : existingDomains) {
                if (existing.getPositionX() != null && existing.getPositionX() > maxX) {
                    maxX = existing.getPositionX() + 250; // 横向排列
                }
                if (existing.getPositionY() != null && existing.getPositionY() > maxY) {
                    maxY = existing.getPositionY() + 50; // 纵向错开
                }
            }

            // 如果是第一个域，使用固定位置；否则排列到后面
            if (existingDomains.isEmpty()) {
                domain.setPositionX(100);
                domain.setPositionY(100);
            } else {
                // 简单的网格布局：每行最多3个
                int gridSize = 3;
                int col = existingDomains.size() % gridSize;
                int row = existingDomains.size() / gridSize;
                domain.setPositionX(100 + col * 250);
                domain.setPositionY(100 + row * 150);
            }
        }

        baseMapper.insert(domain);
        return domain;
    }

    /**
     * 更新域
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DomainCreateRequest request) {
        Domain domain = baseMapper.selectById(id);
        if (domain == null) {
            throw new IllegalArgumentException("域不存在");
        }

        // 检查名称是否重复
        LambdaQueryWrapper<Domain> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Domain::getName, request.getName());
        wrapper.ne(Domain::getId, id);
        if (baseMapper.selectCount(wrapper) > 0) {
            throw new IllegalArgumentException("域名称已存在");
        }

        domain.setName(request.getName());
        domain.setDescription(request.getDescription());
        domain.setParentId(request.getParentId());
        domain.setPositionX(request.getPositionX());
        domain.setPositionY(request.getPositionY());
        baseMapper.updateById(domain);
    }

    /**
     * 删除域
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        // 检查是否有子域
        LambdaQueryWrapper<Domain> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Domain::getParentId, id);
        if (baseMapper.selectCount(wrapper) > 0) {
            throw new IllegalArgumentException("该域下存在子域，无法删除");
        }

        // 检查是否有表
        if (tableInfoMapper.selectByDomainId(id).size() > 0) {
            throw new IllegalArgumentException("该域下存在表，无法删除");
        }

        // 删除相关的关系
        LambdaQueryWrapper<DomainRelation> relationWrapper = new LambdaQueryWrapper<>();
        relationWrapper.eq(DomainRelation::getSourceDomainId, id)
                .or()
                .eq(DomainRelation::getTargetDomainId, id);
        domainRelationMapper.delete(relationWrapper);

        baseMapper.deleteById(id);
    }

    /**
     * 获取域列表
     */
    public List<Domain> list() {
        List<Domain> domains = baseMapper.selectList(null);

        // 查询每个域的表数量
        for (Domain domain : domains) {
            int tableCount = tableInfoMapper.selectByDomainId(domain.getId()).size();
            domain.setTableCount(tableCount);
        }

        return domains;
    }

    /**
     * 获取域树结构
     */
    public List<Domain> getTree() {
        List<Domain> allDomains = baseMapper.selectList(null);

        // 按parentId分组
        Map<Long, List<Domain>> groupedByParent = allDomains.stream()
                .collect(Collectors.groupingBy(d -> d.getParentId() == null ? 0L : d.getParentId()));

        // 构建树形结构
        for (Domain domain : allDomains) {
            Long parentId = domain.getParentId() == null ? 0L : domain.getParentId();
            List<Domain> children = groupedByParent.get(domain.getId());
            if (children != null && !children.isEmpty()) {
                domain.setChildren(children);
            }
        }

        // 返回顶级域
        return groupedByParent.getOrDefault(0L, new ArrayList<>());
    }

    /**
     * 创建域关系
     */
    @Transactional(rollbackFor = Exception.class)
    public void createRelation(DomainRelationCreateRequest request, String userName) {
        DomainRelation relation = new DomainRelation();
        BeanUtils.copyProperties(request, relation);
        relation.setSourceHandle(request.getSourceHandle());
        relation.setTargetHandle(request.getTargetHandle());
        relation.setRelationDirection(request.getRelationDirection());
        relation.setCreatedBy(userName);
        domainRelationMapper.insert(relation);
    }

    /**
     * 删除域关系
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRelation(Long id) {
        domainRelationMapper.deleteById(id);
    }

    /**
     * 获取所有域关系（连线）
     */
    public List<DomainRelation> getAllRelations() {
        return domainRelationMapper.selectList(null);
    }

    /**
     * 保存画布布局
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveLayout(LayoutSaveRequest request) {
        // 更新节点位置
        for (LayoutSaveRequest.NodeLayout node : request.getNodes()) {
            Domain domain = baseMapper.selectById(Long.parseLong(node.getId()));
            if (domain != null) {
                domain.setPositionX(node.getPositionX());
                domain.setPositionY(node.getPositionY());
                baseMapper.updateById(domain);
            }
        }
    }
}
