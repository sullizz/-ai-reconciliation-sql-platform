package com.jd.reconciliation.service;

import com.jd.reconciliation.dto.DDLParseResponse;
import com.jd.reconciliation.entity.ColumnInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hive DDL解析器
 *
 * @author reconciliation-platform
 */
@Slf4j
@Component
public class HiveDDLParser {

    /**
     * 解析DDL语句
     */
    public DDLParseResponse parse(String ddlText) {
        DDLParseResponse response = new DDLParseResponse();

        // 标准化DDL：移除多余空格、换行
        String normalizedDDL = ddlText.replaceAll("\\s+", " ").trim();

        // 提取表名
        response.setTableName(extractTableName(normalizedDDL));

        // 提取表注释
        response.setTableComment(extractTableComment(normalizedDDL));

        // 提取分区字段
        List<String> partitions = extractPartitions(normalizedDDL);
        response.setPartitions(partitions);

        // 提取字段列表
        List<DDLParseResponse.ColumnParseResult> columns = extractColumns(normalizedDDL, partitions);
        response.setColumns(columns);

        return response;
    }

    /**
     * 提取表名
     */
    private String extractTableName(String ddl) {
        Pattern pattern = Pattern.compile("CREATE\\s+(?:EXTERNAL\\s+)?TABLE\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?(?:\\w+\\.)?(\\w+)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(ddl);
        if (matcher.find()) {
            return matcher.group(1);
        }
        throw new IllegalArgumentException("无法解析表名");
    }

    /**
     * 提取表注释
     */
    private String extractTableComment(String ddl) {
        // 表注释在最后一个右括号之后，PARTITIONED BY 之前
        int partitionedIndex = ddl.toUpperCase().indexOf("PARTITIONED BY");
        int lastParenBeforePartition = -1;

        if (partitionedIndex > 0) {
            // 在 PARTITIONED BY 之前找最后一个右括号
            lastParenBeforePartition = ddl.lastIndexOf(')', partitionedIndex);
        } else {
            // 如果没有 PARTITIONED BY，在整个字符串中找最后一个右括号
            lastParenBeforePartition = ddl.lastIndexOf(')');
        }

        if (lastParenBeforePartition >= 0) {
            String afterTableDef = ddl.substring(lastParenBeforePartition + 1);

            // 只在 PARTITIONED BY 或 ROW FORMAT 之前查找 COMMENT
            String searchArea = afterTableDef.split("(?i)PARTITIONED BY|ROW FORMAT")[0];

            Pattern pattern = Pattern.compile("COMMENT\\s+'([^']*)'", Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(searchArea);
            if (matcher.find()) {
                String comment = matcher.group(1);
                return comment.isEmpty() ? null : comment;
            }
        }
        return null;
    }

    /**
     * 提取分区字段
     */
    private List<String> extractPartitions(String ddl) {
        List<String> partitions = new ArrayList<>();

        Pattern pattern = Pattern.compile("PARTITIONED\\s+BY\\s*\\(([^)]+)\\)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(ddl);

        if (matcher.find()) {
            String partitionPart = matcher.group(1);
            // 提取分区字段名
            Pattern columnPattern = Pattern.compile("(\\w+)\\s+(?:\\w+(?:\\([^)]*\\))?)?(?:\\s+COMMENT\\s+'[^']*')?");
            Matcher columnMatcher = columnPattern.matcher(partitionPart);

            while (columnMatcher.find()) {
                partitions.add(columnMatcher.group(1));
            }
        }

        return partitions;
    }

    /**
     * 提取字段列表
     */
    private List<DDLParseResponse.ColumnParseResult> extractColumns(String ddl, List<String> partitions) {
        List<DDLParseResponse.ColumnParseResult> columns = new ArrayList<>();

        // 找到 CREATE TABLE 后的第一个左括号位置
        int createTableEnd = ddl.toUpperCase().indexOf("TABLE");
        int tableKeywordIndex = ddl.indexOf(' ', createTableEnd + 5);

        // 跳过 IF NOT EXISTS
        int searchStart = tableKeywordIndex + 1;
        if (ddl.substring(searchStart).toUpperCase().startsWith("IF NOT EXISTS")) {
            searchStart += 14;
        }

        // 跳过表名（可能包含数据库前缀）
        while (searchStart < ddl.length() && (ddl.charAt(searchStart) == ' ' || Character.isLetterOrDigit(ddl.charAt(searchStart)) || ddl.charAt(searchStart) == '_' || ddl.charAt(searchStart) == '.')) {
            searchStart++;
        }

        // 找到字段列表的左括号
        int columnsStart = ddl.indexOf('(', searchStart);
        if (columnsStart < 0) {
            return columns;
        }

        // 找到对应的右括号（考虑嵌套）
        int columnsEnd = findMatchingParenthesis(ddl, columnsStart);
        if (columnsEnd < 0) {
            return columns;
        }

        // 提取字段定义部分
        String columnsPart = ddl.substring(columnsStart + 1, columnsEnd);

        // 按逗号分割字段（考虑括号内的逗号）
        List<String> columnDefs = splitColumnDefs(columnsPart);

        for (String columnDef : columnDefs) {
            columnDef = columnDef.trim();
            if (columnDef.isEmpty()) {
                continue;
            }

            // 跳过ROW FORMAT、STORED AS等子句
            if (columnDef.matches("(?i)(ROW FORMAT|STORED|LOCATION|TBLPROPERTIES).*")) {
                continue;
            }

            DDLParseResponse.ColumnParseResult column = parseColumn(columnDef, partitions);
            if (column != null) {
                columns.add(column);
            }
        }

        return columns;
    }

    /**
     * 找到匹配的右括号（处理嵌套）
     */
    private int findMatchingParenthesis(String str, int start) {
        int depth = 1;
        for (int i = start + 1; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * 解析单个字段
     */
    private DDLParseResponse.ColumnParseResult parseColumn(String columnDef, List<String> partitions) {
        DDLParseResponse.ColumnParseResult column = new DDLParseResponse.ColumnParseResult();

        // 提取字段名和类型
        Pattern pattern = Pattern.compile("(\\w+)\\s+(\\w+(?:\\([^)]*\\))?)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(columnDef);

        if (!matcher.find()) {
            return null;
        }

        String columnName = matcher.group(1);
        column.setColumnName(columnName);
        column.setColumnType(normalizeType(matcher.group(2)));

        // 判断是否是分区字段
        if (partitions.contains(columnName)) {
            return null; // 分区字段单独处理，不在普通字段列表中
        }

        // 提取字段注释（支持单引号和双引号）
        String comment = null;
        // 先尝试双引号
        Pattern doubleQuotePattern = Pattern.compile("COMMENT\\s+\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
        Matcher doubleQuoteMatcher = doubleQuotePattern.matcher(columnDef);
        if (doubleQuoteMatcher.find()) {
            comment = doubleQuoteMatcher.group(1);
        } else {
            // 尝试单引号
            Pattern singleQuotePattern = Pattern.compile("COMMENT\\s+'([^']*)'", Pattern.CASE_INSENSITIVE);
            Matcher singleQuoteMatcher = singleQuotePattern.matcher(columnDef);
            if (singleQuoteMatcher.find()) {
                comment = singleQuoteMatcher.group(1);
            }
        }

        if (comment != null) {
            column.setColumnComment(comment);
        }

        // 判断是否主键（用户显式配置优先）
        column.setIsPrimary(hasExplicitPrimaryKeyDefinition(columnDef));

        return column;
    }

    /**
     * 分割字段定义（处理括号内的逗号）
     */
    private List<String> splitColumnDefs(String columnsPart) {
        List<String> defs = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int parenLevel = 0;

        for (char c : columnsPart.toCharArray()) {
            if (c == '(') {
                parenLevel++;
                current.append(c);
            } else if (c == ')') {
                parenLevel--;
                current.append(c);
            } else if (c == ',' && parenLevel == 0) {
                defs.add(current.toString().trim());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }

        if (current.length() > 0) {
            defs.add(current.toString().trim());
        }

        return defs;
    }

    /**
     * 标准化字段类型
     */
    private String normalizeType(String rawType) {
        return rawType.toUpperCase()
                .replaceAll("DECIMAL\\(\\d+,\\d+\\)", "DECIMAL")
                .replaceAll("VARCHAR\\(\\d+\\)", "STRING")
                .replaceAll("CHAR\\(\\d+\\)", "STRING")
                .replaceAll("BINARY\\(\\d+\\)", "BINARY");
    }

    private boolean hasExplicitPrimaryKeyDefinition(String columnDef) {
        if (columnDef == null) {
            return false;
        }
        return Pattern.compile("\\bPRIMARY\\s+KEY\\b", Pattern.CASE_INSENSITIVE)
                .matcher(columnDef)
                .find();
    }

    /**
     * 将解析结果转换为ColumnInfo实体
     */
    public ColumnInfo convertToColumnInfo(DDLParseResponse.ColumnParseResult parseResult, Long tableId, int sortOrder) {
        ColumnInfo column = new ColumnInfo();
        column.setTableId(tableId);
        column.setColumnName(parseResult.getColumnName());
        column.setColumnType(parseResult.getColumnType());
        column.setColumnComment(parseResult.getColumnComment());
        column.setIsPrimary(parseResult.getIsPrimary() != null && parseResult.getIsPrimary() ? 1 : 0);
        column.setIsRequired(0);
        column.setSortOrder(sortOrder);
        return column;
    }
}
