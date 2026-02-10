package com.jd.reconciliation.dto;

import java.util.List;

/**
 * DDL解析响应DTO
 *
 * @author reconciliation-platform
 */
public class DDLParseResponse {

    /**
     * 表名
     */
    private String tableName;

    /**
     * 表注释
     */
    private String tableComment;

    /**
     * 字段列表
     */
    private List<ColumnParseResult> columns;

    /**
     * 分区字段列表
     */
    private List<String> partitions;

    // Getters and Setters

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getTableComment() {
        return tableComment;
    }

    public void setTableComment(String tableComment) {
        this.tableComment = tableComment;
    }

    public List<ColumnParseResult> getColumns() {
        return columns;
    }

    public void setColumns(List<ColumnParseResult> columns) {
        this.columns = columns;
    }

    public List<String> getPartitions() {
        return partitions;
    }

    public void setPartitions(List<String> partitions) {
        this.partitions = partitions;
    }

    public static class ColumnParseResult {
        /**
         * 字段名
         */
        private String columnName;

        /**
         * 字段类型
         */
        private String columnType;

        /**
         * 字段注释
         */
        private String columnComment;

        /**
         * 是否主键
         */
        private Boolean isPrimary;

        // Getters and Setters

        public String getColumnName() {
            return columnName;
        }

        public void setColumnName(String columnName) {
            this.columnName = columnName;
        }

        public String getColumnType() {
            return columnType;
        }

        public void setColumnType(String columnType) {
            this.columnType = columnType;
        }

        public String getColumnComment() {
            return columnComment;
        }

        public void setColumnComment(String columnComment) {
            this.columnComment = columnComment;
        }

        public Boolean getIsPrimary() {
            return isPrimary;
        }

        public void setIsPrimary(Boolean isPrimary) {
            this.isPrimary = isPrimary;
        }
    }
}
