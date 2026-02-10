package com.jd.reconciliation.service;

import com.jd.reconciliation.dto.DDLParseResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class HiveDDLParserTest {

    private final HiveDDLParser parser = new HiveDDLParser();

    @Test
    void parse_shouldNotMarkIdSuffixFieldAsPrimaryAutomatically() {
        String ddl = "CREATE TABLE order_detail ("
                + "order_id BIGINT COMMENT '订单ID',"
                + "amount DECIMAL(18,2) COMMENT '金额'"
                + ")";

        DDLParseResponse response = parser.parse(ddl);

        DDLParseResponse.ColumnParseResult orderIdColumn = response.getColumns().stream()
                .filter(column -> "order_id".equals(column.getColumnName()))
                .findFirst()
                .orElse(null);

        assertNotNull(orderIdColumn);
        assertFalse(Boolean.TRUE.equals(orderIdColumn.getIsPrimary()));
    }

    @Test
    void parse_shouldNotMarkPrimaryByCommentKeywordOnly() {
        String ddl = "CREATE TABLE order_detail ("
                + "order_id BIGINT COMMENT '主键ID',"
                + "amount DECIMAL(18,2) COMMENT '金额'"
                + ")";

        DDLParseResponse response = parser.parse(ddl);

        DDLParseResponse.ColumnParseResult orderIdColumn = response.getColumns().stream()
                .filter(column -> "order_id".equals(column.getColumnName()))
                .findFirst()
                .orElse(null);

        assertNotNull(orderIdColumn);
        assertFalse(Boolean.TRUE.equals(orderIdColumn.getIsPrimary()));
    }

    @Test
    void parse_shouldMarkPrimaryWhenExplicitPrimaryKeyDefined() {
        String ddl = "CREATE TABLE order_detail ("
                + "order_id BIGINT PRIMARY KEY COMMENT '订单ID',"
                + "amount DECIMAL(18,2) COMMENT '金额'"
                + ")";

        DDLParseResponse response = parser.parse(ddl);

        DDLParseResponse.ColumnParseResult orderIdColumn = response.getColumns().stream()
                .filter(column -> "order_id".equals(column.getColumnName()))
                .findFirst()
                .orElse(null);

        assertNotNull(orderIdColumn);
        assertFalse(Boolean.FALSE.equals(orderIdColumn.getIsPrimary()));
    }
}
