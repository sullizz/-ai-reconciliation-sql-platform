package com.jd.reconciliation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jd.reconciliation.dto.DDLParseRequest;
import com.jd.reconciliation.dto.DDLParseResponse;
import com.jd.reconciliation.dto.TableCreateRequest;
import com.jd.reconciliation.entity.ColumnInfo;
import com.jd.reconciliation.entity.TableInfo;
import com.jd.reconciliation.mapper.ColumnInfoMapper;
import com.jd.reconciliation.mapper.TableInfoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TableServiceTest {

    @SuppressWarnings("unchecked")
    private LambdaQueryWrapper<TableInfo> anyTableWrapper() {
        return any(LambdaQueryWrapper.class);
    }

    @SuppressWarnings("unchecked")
    private LambdaQueryWrapper<ColumnInfo> anyColumnWrapper() {
        return any(LambdaQueryWrapper.class);
    }

    @Mock
    private ColumnInfoMapper columnInfoMapper;

    @Mock
    private HiveDDLParser ddlParser;

    @Mock
    private TableInfoMapper tableInfoMapper;

    @InjectMocks
    private TableService tableService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(tableService, "baseMapper", tableInfoMapper);
    }

    @Test
    void parseDDL_shouldExcludeMetadataFields() {
        DDLParseRequest request = new DDLParseRequest();
        request.setDdlText("ddl");

        when(ddlParser.parse("ddl")).thenReturn(buildParseResponse(
                "order_detail",
                List.of("order_id", "start_date", "source_ip", "amount")
        ));

        DDLParseResponse response = tableService.parseDDL(request);

        assertEquals(
                List.of("order_id", "amount"),
                response.getColumns().stream().map(DDLParseResponse.ColumnParseResult::getColumnName).collect(Collectors.toList())
        );
    }

    @Test
    void create_shouldPersistOnlyBusinessColumns() {
        TableCreateRequest request = new TableCreateRequest();
        request.setDomainId(1L);
        request.setDdlText("ddl-create");

        when(ddlParser.parse("ddl-create")).thenReturn(buildParseResponse(
                "order_detail",
                List.of("order_id", "start_date", "source_tb", "amount")
        ));
        when(tableInfoMapper.selectCount(anyTableWrapper())).thenReturn(0L);
        doAnswer(invocation -> {
            TableInfo tableInfo = invocation.getArgument(0);
            tableInfo.setId(100L);
            return 1;
        }).when(tableInfoMapper).insert(any(TableInfo.class));
        when(tableInfoMapper.selectById(100L)).thenReturn(newTable(100L, 1L));
        when(columnInfoMapper.selectByTableId(100L)).thenReturn(Collections.emptyList());
        when(columnInfoMapper.selectPartitionsByTableId(100L)).thenReturn(Collections.emptyList());
        when(ddlParser.convertToColumnInfo(any(DDLParseResponse.ColumnParseResult.class), eq(100L), anyInt()))
                .thenAnswer(invocation -> buildColumnInfo(invocation.getArgument(0), invocation.getArgument(1), invocation.getArgument(2)));

        tableService.create(request, "tester");

        ArgumentCaptor<ColumnInfo> captor = ArgumentCaptor.forClass(ColumnInfo.class);
        verify(columnInfoMapper, times(2)).insert(captor.capture());
        assertEquals(
                List.of("order_id", "amount"),
                captor.getAllValues().stream().map(ColumnInfo::getColumnName).collect(Collectors.toList())
        );
    }

    @Test
    void update_shouldPersistOnlyBusinessColumns() {
        Long tableId = 66L;
        TableCreateRequest request = new TableCreateRequest();
        request.setDomainId(2L);
        request.setDdlText("ddl-update");

        TableInfo existing = newTable(tableId, 2L);
        existing.setTableName("old_table");

        when(tableInfoMapper.selectById(tableId)).thenReturn(existing);
        when(ddlParser.parse("ddl-update")).thenReturn(buildParseResponse(
                "new_table",
                List.of("user_id", "change_code", "source_db", "biz_value")
        ));
        when(tableInfoMapper.selectCount(anyTableWrapper())).thenReturn(0L);
        when(ddlParser.convertToColumnInfo(any(DDLParseResponse.ColumnParseResult.class), eq(tableId), anyInt()))
                .thenAnswer(invocation -> buildColumnInfo(invocation.getArgument(0), invocation.getArgument(1), invocation.getArgument(2)));

        tableService.update(tableId, request);

        ArgumentCaptor<ColumnInfo> captor = ArgumentCaptor.forClass(ColumnInfo.class);
        verify(columnInfoMapper, times(2)).insert(captor.capture());
        verify(columnInfoMapper).delete(anyColumnWrapper());
        assertEquals(
                List.of("user_id", "biz_value"),
                captor.getAllValues().stream().map(ColumnInfo::getColumnName).collect(Collectors.toList())
        );
    }

    private DDLParseResponse buildParseResponse(String tableName, List<String> columnNames) {
        DDLParseResponse response = new DDLParseResponse();
        response.setTableName(tableName);
        response.setColumns(columnNames.stream().map(name -> {
            DDLParseResponse.ColumnParseResult column = new DDLParseResponse.ColumnParseResult();
            column.setColumnName(name);
            column.setColumnType("STRING");
            return column;
        }).collect(Collectors.toList()));
        response.setPartitions(Collections.emptyList());
        return response;
    }

    private ColumnInfo buildColumnInfo(DDLParseResponse.ColumnParseResult parseColumn, Long tableId, Integer sortOrder) {
        ColumnInfo columnInfo = new ColumnInfo();
        columnInfo.setTableId(tableId);
        columnInfo.setColumnName(parseColumn.getColumnName());
        columnInfo.setColumnType(parseColumn.getColumnType());
        columnInfo.setSortOrder(sortOrder);
        columnInfo.setIsPartition(0);
        return columnInfo;
    }

    private TableInfo newTable(Long tableId, Long domainId) {
        TableInfo tableInfo = new TableInfo();
        tableInfo.setId(tableId);
        tableInfo.setDomainId(domainId);
        return tableInfo;
    }
}
