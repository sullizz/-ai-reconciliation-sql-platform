package com.jd.reconciliation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jd.reconciliation.dto.DDLParseRequest;
import com.jd.reconciliation.dto.DDLParseResponse;
import com.jd.reconciliation.dto.TableCreateRequest;
import com.jd.reconciliation.entity.ColumnInfo;
import com.jd.reconciliation.entity.TableInfo;
import com.jd.reconciliation.mapper.ColumnInfoMapper;
import com.jd.reconciliation.mapper.TableInfoMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 表管理服务
 *
 * @author reconciliation-platform
 */
@Service
public class TableService extends ServiceImpl<TableInfoMapper, TableInfo> {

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

    private final ColumnInfoMapper columnInfoMapper;
    private final HiveDDLParser ddlParser;

    public TableService(ColumnInfoMapper columnInfoMapper, HiveDDLParser ddlParser) {
        this.columnInfoMapper = columnInfoMapper;
        this.ddlParser = ddlParser;
    }

    /**
     * 解析DDL语句
     */
    public DDLParseResponse parseDDL(DDLParseRequest request) {
        DDLParseResponse parseResult = ddlParser.parse(request.getDdlText());
        applyMetadataFilter(parseResult);
        return parseResult;
    }

    /**
     * 创建表
     */
    @Transactional(rollbackFor = Exception.class)
    public TableInfo create(TableCreateRequest request, String userName) {
        // 先解析DDL
        DDLParseResponse parseResult = ddlParser.parse(request.getDdlText());
        applyMetadataFilter(parseResult);

        // 检查表名是否重复
        LambdaQueryWrapper<TableInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TableInfo::getDomainId, request.getDomainId());
        wrapper.eq(TableInfo::getTableName, parseResult.getTableName());
        if (baseMapper.selectCount(wrapper) > 0) {
            throw new IllegalArgumentException("该表已存在");
        }

        // 创建表信息
        TableInfo tableInfo = new TableInfo();
        tableInfo.setDomainId(request.getDomainId());
        tableInfo.setTableName(parseResult.getTableName());
        tableInfo.setTableComment(parseResult.getTableComment());
        tableInfo.setDdlText(request.getDdlText());
        tableInfo.setDatabaseName(request.getDatabaseName());
        tableInfo.setCreatedBy(userName);
        baseMapper.insert(tableInfo);

        // 创建字段信息
        int sortOrder = 1;
        for (DDLParseResponse.ColumnParseResult column : parseResult.getColumns()) {
            ColumnInfo columnInfo = ddlParser.convertToColumnInfo(column, tableInfo.getId(), sortOrder++);
            columnInfoMapper.insert(columnInfo);
        }

        // 创建分区字段
        if (parseResult.getPartitions() != null && !parseResult.getPartitions().isEmpty()) {
            for (String partitionName : parseResult.getPartitions()) {
                ColumnInfo partitionColumn = new ColumnInfo();
                partitionColumn.setTableId(tableInfo.getId());
                partitionColumn.setColumnName(partitionName);
                partitionColumn.setColumnType("STRING");
                partitionColumn.setIsPartition(1);
                partitionColumn.setSortOrder(sortOrder++);
                columnInfoMapper.insert(partitionColumn);
            }
        }

        return getDetailById(tableInfo.getId());
    }

    /**
     * 更新表
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TableCreateRequest request) {
        TableInfo tableInfo = baseMapper.selectById(id);
        if (tableInfo == null) {
            throw new IllegalArgumentException("表不存在");
        }

        // 解析新的DDL
        DDLParseResponse parseResult = ddlParser.parse(request.getDdlText());
        applyMetadataFilter(parseResult);

        // 检查重名（排除当前表）
        LambdaQueryWrapper<TableInfo> duplicateWrapper = new LambdaQueryWrapper<>();
        duplicateWrapper.eq(TableInfo::getDomainId, tableInfo.getDomainId());
        duplicateWrapper.eq(TableInfo::getTableName, parseResult.getTableName());
        duplicateWrapper.ne(TableInfo::getId, id);
        if (baseMapper.selectCount(duplicateWrapper) > 0) {
            throw new IllegalArgumentException("该表已存在");
        }

        // 更新表信息
        tableInfo.setTableName(parseResult.getTableName());
        tableInfo.setTableComment(parseResult.getTableComment());
        tableInfo.setDdlText(request.getDdlText());
        tableInfo.setDatabaseName(request.getDatabaseName());
        baseMapper.updateById(tableInfo);

        // 删除旧字段
        LambdaQueryWrapper<ColumnInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ColumnInfo::getTableId, id);
        columnInfoMapper.delete(wrapper);

        // 创建新字段
        int sortOrder = 1;
        for (DDLParseResponse.ColumnParseResult column : parseResult.getColumns()) {
            ColumnInfo columnInfo = ddlParser.convertToColumnInfo(column, tableInfo.getId(), sortOrder++);
            columnInfoMapper.insert(columnInfo);
        }

        // 创建分区字段
        if (parseResult.getPartitions() != null && !parseResult.getPartitions().isEmpty()) {
            for (String partitionName : parseResult.getPartitions()) {
                ColumnInfo partitionColumn = new ColumnInfo();
                partitionColumn.setTableId(tableInfo.getId());
                partitionColumn.setColumnName(partitionName);
                partitionColumn.setColumnType("STRING");
                partitionColumn.setIsPartition(1);
                partitionColumn.setSortOrder(sortOrder++);
                columnInfoMapper.insert(partitionColumn);
            }
        }
    }

    /**
     * 删除表
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        // 删除字段
        LambdaQueryWrapper<ColumnInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ColumnInfo::getTableId, id);
        columnInfoMapper.delete(wrapper);

        // 删除表
        baseMapper.deleteById(id);
    }

    /**
     * 根据域ID获取表列表
     */
    public List<TableInfo> listByDomainId(Long domainId) {
        List<TableInfo> tables = baseMapper.selectByDomainId(domainId);

        // 为每个表加载字段列表
        for (TableInfo table : tables) {
            List<ColumnInfo> columns = columnInfoMapper.selectByTableId(table.getId());
            table.setColumns(columns);

            // 加载分区字段
            List<String> partitions = columnInfoMapper.selectPartitionsByTableId(table.getId());
            table.setPartitions(partitions);
        }

        return tables;
    }

    /**
     * 获取表详情（包含字段）
     */
    public TableInfo getDetailById(Long id) {
        TableInfo tableInfo = baseMapper.selectById(id);
        if (tableInfo == null) {
            throw new IllegalArgumentException("表不存在");
        }

        // 加载字段列表
        List<ColumnInfo> columns = columnInfoMapper.selectByTableId(id);
        tableInfo.setColumns(columns);

        // 加载分区字段
        List<String> partitions = columnInfoMapper.selectPartitionsByTableId(id);
        tableInfo.setPartitions(partitions);

        return tableInfo;
    }

    private void applyMetadataFilter(DDLParseResponse parseResult) {
        if (parseResult == null) {
            return;
        }

        parseResult.setColumns(filterBusinessColumns(parseResult.getColumns()));
    }

    private List<DDLParseResponse.ColumnParseResult> filterBusinessColumns(List<DDLParseResponse.ColumnParseResult> columns) {
        if (columns == null || columns.isEmpty()) {
            return Collections.emptyList();
        }

        return columns.stream()
                .filter(Objects::nonNull)
                .filter(column -> !isMetadataField(column.getColumnName()))
                .collect(Collectors.toList());
    }

    private boolean isMetadataField(String columnName) {
        if (columnName == null) {
            return false;
        }
        return METADATA_FIELD_BLACKLIST.contains(columnName.trim().toLowerCase());
    }
}
