package com.jd.reconciliation.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jd.reconciliation.dto.*;
import com.jd.reconciliation.entity.*;
import com.jd.reconciliation.mapper.*;
import javax.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI服务 - 生成核对SQL
 *
 * @author reconciliation-platform
 */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private final ReconciliationConfigMapper configMapper;
    private final ReconciliationTableMapper reconciliationTableMapper;
    private final ReconciliationFieldMappingMapper fieldMappingMapper;
    private final TableInfoMapper tableInfoMapper;
    private final ColumnInfoMapper columnInfoMapper;
    private final AiConversationMapper conversationMapper;

    @Value("${ai.provider:glm}")
    private String aiProvider;

    @Value("${ai.api-key:}")
    private String apiKey;

    @Value("${ai.base-url:}")
    private String baseUrl;

    @Value("${ai.mock:true}")
    private boolean mockMode;

    @Value("${ai.model:glm-4}")
    private String model;

    @Value("${ai.timeout:60000}")
    private int timeout;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AiService(ReconciliationConfigMapper configMapper,
                     ReconciliationTableMapper reconciliationTableMapper,
                     ReconciliationFieldMappingMapper fieldMappingMapper,
                     TableInfoMapper tableInfoMapper,
                     ColumnInfoMapper columnInfoMapper,
                     AiConversationMapper conversationMapper) {
        this.configMapper = configMapper;
        this.reconciliationTableMapper = reconciliationTableMapper;
        this.fieldMappingMapper = fieldMappingMapper;
        this.tableInfoMapper = tableInfoMapper;
        this.columnInfoMapper = columnInfoMapper;
        this.conversationMapper = conversationMapper;
    }

    @PostConstruct
    private void configureRestTemplateTimeout() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        restTemplate.setRequestFactory(requestFactory);
    }

    /**
     * 生成SQL（首次）
     */
    public GenerateSqlResponse generateSql(GenerateSqlRequest request, String userName) {
        // 构建AI输入上下文
        Map<String, Object> context = buildContext(request);

        // 构建Prompt
        String prompt = buildPrompt(request.getUserDescription(), context);

        // 调用AI模型
        String aiResponse = callAI(prompt);

        // 解析AI响应
        GenerateSqlResponse response = parseAIResponse(aiResponse);

        // 保存对话历史
        saveConversation(response.getConversationId(), request.getConfigId(), "user", request.getUserDescription());
        saveConversation(response.getConversationId(), request.getConfigId(), "assistant", response.getSql());

        return response;
    }

    /**
     * 继续对话
     */
    public GenerateSqlResponse continueChat(ContinueChatRequest request) {
        // 加载历史对话
        List<AiConversation> history = conversationMapper.selectByConversationIdOrderByTime(
                request.getConversationId()
        );

        if (history.isEmpty()) {
            throw new RuntimeException("对话记录不存在: " + request.getConversationId());
        }

        // 获取configId
        Long configId = history.get(0).getConfigId();

        // 构建上下文
        GenerateSqlRequest contextRequest = new GenerateSqlRequest();
        contextRequest.setConfigId(configId);
        Map<String, Object> context = buildContext(contextRequest);

        // 构建包含历史的消息列表
        List<Map<String, String>> messages = new ArrayList<>();

        // 添加系统提示
        messages.add(Map.of("role", "system", "content",
                "你是一个Hive SQL专家，专门生成数据核对SQL。" +
                "根据用户的反馈和要求，优化或修改之前生成的SQL。" +
                "如果用户是在询问原因、解释逻辑或讨论方案，请只给出清晰解释，不要强行输出SQL。" +
                "如果用户明确要求修改SQL，请返回完整可执行SQL，建议放在```sql代码块中。"));

        // 添加历史对话
        for (AiConversation conv : history) {
            messages.add(Map.of(
                    "role", conv.getRole(),
                    "content", conv.getContent()
            ));
        }

        // 添加当前用户消息
        messages.add(Map.of("role", "user", "content", request.getUserMessage()));

        // 调用AI模型
        String aiResponse = callAIWithMessages(messages);

        // 解析AI响应（可能返回SQL，也可能仅返回解释）
        GenerateSqlResponse response = parseContinueChatResponse(aiResponse);
        response.setConversationId(request.getConversationId());

        // 保存新的对话记录
        saveConversation(request.getConversationId(), configId, "user", request.getUserMessage());
        String assistantContent = Boolean.TRUE.equals(response.getSqlUpdated())
                ? response.getSql()
                : response.getAssistantMessage();
        saveConversation(request.getConversationId(), configId, "assistant", assistantContent);

        return response;
    }

    /**
     * 构建上下文
     */
    private Map<String, Object> buildContext(GenerateSqlRequest request) {
        Map<String, Object> context = new HashMap<>();

        // 如果提供了configId，加载配置信息
        if (request.getConfigId() != null) {
            ReconciliationConfig config = configMapper.selectById(request.getConfigId());
            if (config != null) {
                context.put("config", config);

                // 加载涉及的表
                List<ReconciliationTable> tables = reconciliationTableMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ReconciliationTable>()
                                .eq(ReconciliationTable::getConfigId, request.getConfigId())
                );
                context.put("tables", tables);

                // 加载表详情和字段
                Map<String, Object> tableDetails = new HashMap<>();
                for (ReconciliationTable rt : tables) {
                    TableInfo tableInfo = tableInfoMapper.selectById(rt.getTableId());
                    if (tableInfo == null) {
                        continue;
                    }
                    List<ColumnInfo> columns = columnInfoMapper.selectByTableId(rt.getTableId());
                    tableInfo.setColumns(columns);
                    tableDetails.put(rt.getTableRole(), tableInfo);
                }
                context.put("tableDetails", tableDetails);

                // 加载字段映射
                List<ReconciliationFieldMapping> mappings = fieldMappingMapper.selectByConfigIdWithFieldNames(
                        request.getConfigId());
                context.put("fieldMappings", mappings);
            }
        }

        return context;
    }

    /**
     * 构建AI Prompt
     */
    private String buildPrompt(String userDescription, Map<String, Object> context) {
        StringBuilder prompt = new StringBuilder();

        // 系统提示
        prompt.append("你是一个Hive SQL专家，专门生成数据核对SQL。\n\n");
        prompt.append("## 核对类型说明\n");
        prompt.append("- 数值相等：两个表的数值字段应该完全一致\n");
        prompt.append("- 数值范围：允许一定的误差范围（容差）\n");
        prompt.append("- 记录数：核对两张表的记录数是否一致\n");
        prompt.append("- 完整性：源表记录在目标表中的覆盖情况\n\n");

        prompt.append("## SQL生成要求\n");
        prompt.append("1. 使用分区裁剪：优先使用分区字段过滤数据\n");
        prompt.append("2. 合理使用JOIN：根据核对类型选择INNER/LEFT/FULL JOIN\n");
        prompt.append("3. 添加注释：说明SQL的用途和关键逻辑\n");
        prompt.append("4. 格式化：缩进清晰，关键字大写\n");
        prompt.append("5. 性能优化：避免全表扫描，合理使用索引字段\n\n");

        // 用户需求
        prompt.append("## 用户需求\n");
        prompt.append(userDescription).append("\n\n");

        // 上下文信息
        if (context.containsKey("config")) {
            ReconciliationConfig config = (ReconciliationConfig) context.get("config");
            prompt.append("## 核对配置\n");
            prompt.append("核对类型: ").append(config.getCheckType()).append("\n");
            prompt.append("核对方式: ").append(config.getCheckMode()).append("\n");
            if (config.getTimeField() != null) {
                prompt.append("时间字段: ").append(config.getTimeField()).append("\n");
            }
            if (config.getTolerance() != null) {
                prompt.append("容差范围: ±").append(config.getTolerance()).append("\n");
            }
            prompt.append("\n");

            // 表信息
            @SuppressWarnings("unchecked")
            Map<String, TableInfo> tableDetails = (Map<String, TableInfo>) context.get("tableDetails");
            if (tableDetails != null) {
                prompt.append("## 涉及的表\n");
                for (Map.Entry<String, TableInfo> entry : tableDetails.entrySet()) {
                    TableInfo table = entry.getValue();
                    prompt.append(entry.getKey()).append("表: ").append(table.getTableName());
                    if (table.getTableComment() != null) {
                        prompt.append(" (").append(table.getTableComment()).append(")");
                    }
                    prompt.append("\n字段列表:\n");
                    for (ColumnInfo col : table.getColumns()) {
                        prompt.append("  - ").append(col.getColumnName())
                                .append(" ").append(col.getColumnType());
                        if (col.getColumnComment() != null) {
                            prompt.append(" COMMENT '").append(col.getColumnComment()).append("'");
                        }
                        prompt.append("\n");
                    }
                    prompt.append("\n");
                }
            }

            // 字段映射
            @SuppressWarnings("unchecked")
            List<ReconciliationFieldMapping> mappings = (List<ReconciliationFieldMapping>) context.get("fieldMappings");
            if (mappings != null && !mappings.isEmpty()) {
                prompt.append("## 字段映射关系\n");
                for (ReconciliationFieldMapping mapping : mappings) {
                    prompt.append(mapping.getSourceFieldName())
                            .append(" → ")
                            .append(mapping.getTargetFieldName())
                            .append(" (").append(mapping.getMappingType()).append(")\n");
                }
                prompt.append("\n");
            }
        }

        prompt.append("请根据以上信息，生成核对SQL。直接输出SQL，不需要额外说明。");

        return prompt.toString();
    }

    /**
     * 调用AI模型
     */
    private String callAI(String prompt) {
        List<Map<String, String>> messages = Arrays.asList(
                Map.of("role", "user", "content", prompt)
        );
        return callAIWithMessages(messages);
    }

    /**
     * 调用AI模型（带消息列表）
     */
    private String callAIWithMessages(List<Map<String, String>> messages) {
        // 模拟模式：返回生成的示例SQL
        if (mockMode || apiKey == null || apiKey.isEmpty()) {
            log.info("使用模拟模式生成SQL");
            String userPrompt = messages.stream()
                    .filter(m -> "user".equals(m.get("role")))
                    .map(m -> m.get("content"))
                    .findFirst()
                    .orElse("");
            return generateMockSql(userPrompt);
        }

        try {
            String url = getApiUrl();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // 根据不同的AI提供商设置认证头
            if ("glm".equalsIgnoreCase(aiProvider)) {
                // 智谱AI使用 Authorization: Bearer <api_key>
                headers.setBearerAuth(apiKey);
            } else {
                // 其他提供商使用标准Bearer token
                headers.setBearerAuth(apiKey);
            }

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 2000);

            log.info("调用AI服务: provider={}, model={}, url={}", aiProvider, model, url);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

            log.info("AI服务响应状态: {}", response.getStatusCode());

            if (response.getStatusCode() == HttpStatus.OK) {
                return extractContentFromResponse(response.getBody());
            } else {
                log.error("AI服务响应失败: {}, body={}", response.getStatusCode(), response.getBody());
                throw new RuntimeException("AI服务调用失败: " + response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("调用AI服务异常", e);
            throw new RuntimeException("AI服务调用失败: " + e.getMessage());
        }
    }

    /**
     * 生成模拟SQL（用于测试）
     */
    private String generateMockSql(String prompt) {
        // 分析prompt，提取表名和字段
        String sourceTable = extractTableName(prompt, "source") != null ? extractTableName(prompt, "source") : "order_detail";
        String targetTable = extractTableName(prompt, "target") != null ? extractTableName(prompt, "target") : "settle_detail";

        return "-- 数据核对SQL（模拟生成）\n" +
                "-- 核对订单明细和结算明细的金额一致性\n" +
                "SELECT\n" +
                "    COALESCE(s.order_id, t.order_id) AS order_id,\n" +
                "    s.amount AS source_amount,\n" +
                "    t.settle_amount AS target_amount,\n" +
                "    ABS(s.amount - t.settle_amount) AS diff_amount,\n" +
                "    CASE\n" +
                "        WHEN s.amount IS NULL THEN '源表缺失'\n" +
                "        WHEN t.settle_amount IS NULL THEN '目标表缺失'\n" +
                "        WHEN ABS(s.amount - t.settle_amount) <= 0.01 THEN '一致'\n" +
                "        ELSE '不一致'\n" +
                "    END AS check_result\n" +
                "FROM (\n" +
                "    SELECT order_id, amount\n" +
                "    FROM " + sourceTable + "\n" +
                "    WHERE dt = '${bizdate}'\n" +
                "    AND status = 1\n" +
                ") s\n" +
                "FULL OUTER JOIN (\n" +
                "    SELECT order_id, settle_amount\n" +
                "    FROM " + targetTable + "\n" +
                "    WHERE dt = '${bizdate}'\n" +
                "    AND settle_status = 1\n" +
                ") t ON s.order_id = t.order_id\n" +
                "HAVING ABS(s.amount - t.settle_amount) > 0.01\n" +
                "   OR s.amount IS NULL\n" +
                "   OR t.settle_amount IS NULL\n" +
                "ORDER BY diff_amount DESC\n" +
                "LIMIT 1000;";
    }

    /**
     * 从prompt中提取表名（简化版）
     */
    private String extractTableName(String prompt, String type) {
        // 简单的提取逻辑，实际可以更复杂
        if (prompt.contains("order_detail")) return "order_detail";
        if (prompt.contains("settle_detail")) return "settle_detail";
        return null;
    }

    /**
     * 获取API URL
     */
    private String getApiUrl() {
        if ("glm".equalsIgnoreCase(aiProvider)) {
            // 智谱GLM API
            return "https://open.bigmodel.cn/api/paas/v4/chat/completions";
        } else if ("deepseek".equalsIgnoreCase(aiProvider)) {
            // DeepSeek API
            return "https://api.deepseek.com/v1/chat/completions";
        }
        return baseUrl + "/v1/chat/completions";
    }

    /**
     * 从AI响应中提取内容
     */
    private String extractContentFromResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode choices = root.get("choices");
            if (choices != null && choices.isArray() && choices.size() > 0) {
                JsonNode message = choices.get(0).get("message");
                if (message != null) {
                    JsonNode content = message.get("content");
                    if (content != null) {
                        return content.asText();
                    }
                }
            }
            throw new RuntimeException("无法解析AI响应");
        } catch (Exception e) {
            log.error("解析AI响应失败", e);
            throw new RuntimeException("解析AI响应失败: " + e.getMessage());
        }
    }

    /**
     * 解析AI响应
     */
    private GenerateSqlResponse parseAIResponse(String aiResponse) {
        GenerateSqlResponse response = new GenerateSqlResponse();
        response.setConversationId(UUID.randomUUID().toString());
        response.setIsComplete(true);
        response.setHasQuestion(false);

        // 提取SQL（优先提取```sql代码块）
        String sql = extractSqlFromText(aiResponse);
        if (sql.isEmpty()) {
            sql = aiResponse == null ? "" : aiResponse.trim();
        }
        response.setSql(sql);
        response.setSqlUpdated(true);
        response.setAssistantMessage("SQL已生成，你可以继续提问或修改。");

        // 生成建议
        List<String> suggestions = new ArrayList<>();
        suggestions.add("建议在执行前检查分区字段是否正确");
        suggestions.add("建议先在小数据量上测试");
        response.setSuggestions(suggestions);

        return response;
    }

    /**
     * 解析继续对话响应（兼容“更新SQL”与“仅解释原因”两种场景）
     */
    private GenerateSqlResponse parseContinueChatResponse(String aiResponse) {
        GenerateSqlResponse response = new GenerateSqlResponse();
        response.setIsComplete(true);
        response.setHasQuestion(false);
        response.setSuggestions(Collections.emptyList());

        String sql = extractSqlFromText(aiResponse);
        if (!sql.isEmpty()) {
            response.setSql(sql);
            response.setSqlUpdated(true);

            String assistantMessage = removeSqlCodeBlock(aiResponse);
            if (assistantMessage.isEmpty()) {
                assistantMessage = "已按你的诉求更新SQL。";
            }
            response.setAssistantMessage(assistantMessage);
            return response;
        }

        String plainText = aiResponse == null ? "" : aiResponse.trim();
        response.setSql("");
        response.setSqlUpdated(false);
        response.setAssistantMessage(
                plainText.isEmpty()
                        ? "我已分析当前SQL。如果你希望我直接改写SQL，请明确你的修改要求。"
                        : plainText
        );
        return response;
    }

    private String extractSqlFromText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "";
        }

        Matcher sqlBlockMatcher = Pattern.compile("(?is)```\\s*sql\\s*(.*?)```").matcher(text);
        if (sqlBlockMatcher.find()) {
            return sqlBlockMatcher.group(1).trim();
        }

        Matcher genericBlockMatcher = Pattern.compile("(?is)```(?:\\w+)?\\s*(.*?)```").matcher(text);
        if (genericBlockMatcher.find()) {
            String content = genericBlockMatcher.group(1).trim();
            if (looksLikeSql(content)) {
                return content;
            }
            return "";
        }

        String normalized = text.trim();
        return looksLikeSql(normalized) ? normalized : "";
    }

    private boolean looksLikeSql(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        String normalized = text.trim().toLowerCase(Locale.ROOT);
        return (normalized.contains("select") && normalized.contains("from"))
                || normalized.startsWith("with ")
                || normalized.startsWith("insert ")
                || normalized.startsWith("update ")
                || normalized.startsWith("delete ");
    }

    private String removeSqlCodeBlock(String text) {
        if (text == null) {
            return "";
        }
        String withoutSqlBlock = text.replaceFirst("(?is)```\\s*sql\\s*.*?```", "").trim();
        if (!withoutSqlBlock.isEmpty()) {
            return withoutSqlBlock;
        }
        return text.replaceFirst("(?is)```(?:\\w+)?\\s*.*?```", "").trim();
    }

    /**
     * 调用LLM推荐字段映射
     */
    public List<FieldMappingSuggestion> recommendFieldMappingsByLlm(String sourceTableName,
                                                                    String targetTableName,
                                                                    List<ColumnInfo> sourceColumns,
                                                                    List<ColumnInfo> targetColumns) {
        if (sourceColumns == null || sourceColumns.isEmpty() || targetColumns == null || targetColumns.isEmpty()) {
            return Collections.emptyList();
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sourceTable", sourceTableName);
            payload.put("targetTable", targetTableName);
            payload.put("sourceColumns", buildColumnPayload(sourceColumns));
            payload.put("targetColumns", buildColumnPayload(targetColumns));

            String prompt = "请你根据下面两张表的字段信息推荐映射关系。\n"
                    + "要求：\n"
                    + "1. 仅返回JSON，不要markdown，不要解释文字。\n"
                    + "2. JSON格式为数组，元素结构："
                    + "{\"sourceFieldId\":数字,\"targetFieldId\":数字,\"confidence\":0-1小数,\"reason\":\"简要原因\"}。\n"
                    + "3. 最多返回10条，按confidence降序。\n"
                    + "4. 只返回你有把握的字段映射。\n\n"
                    + "输入数据如下：\n"
                    + objectMapper.writeValueAsString(payload);

            List<Map<String, String>> messages = Arrays.asList(
                    Map.of("role", "system", "content", "你是数据建模与字段映射专家，擅长识别跨表同义字段和业务主键关系。"),
                    Map.of("role", "user", "content", prompt)
            );

            String aiResponse = callAIWithMessages(messages);
            return parseFieldMappingSuggestions(aiResponse);
        } catch (Exception e) {
            throw new RuntimeException("LLM推荐字段映射失败: " + e.getMessage(), e);
        }
    }

    private List<Map<String, Object>> buildColumnPayload(List<ColumnInfo> columns) {
        List<Map<String, Object>> payload = new ArrayList<>();
        for (ColumnInfo column : columns) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", column.getId());
            item.put("name", column.getColumnName());
            item.put("type", column.getColumnType());
            item.put("comment", column.getColumnComment());
            payload.add(item);
        }
        return payload;
    }

    private List<FieldMappingSuggestion> parseFieldMappingSuggestions(String aiResponse) {
        try {
            String normalized = normalizeJsonResponse(aiResponse);
            JsonNode root = objectMapper.readTree(normalized);

            JsonNode mappingsNode = root;
            if (!root.isArray()) {
                if (root.has("mappings")) {
                    mappingsNode = root.get("mappings");
                } else if (root.has("data")) {
                    mappingsNode = root.get("data");
                }
            }

            if (mappingsNode == null || !mappingsNode.isArray()) {
                return Collections.emptyList();
            }

            List<FieldMappingSuggestion> suggestions = new ArrayList<>();
            Set<String> deduplicatedPairs = new HashSet<>();

            for (JsonNode item : mappingsNode) {
                Long sourceFieldId = readLong(item, "sourceFieldId", "source_field_id");
                Long targetFieldId = readLong(item, "targetFieldId", "target_field_id");

                if (sourceFieldId == null || targetFieldId == null) {
                    continue;
                }

                String pairKey = sourceFieldId + "-" + targetFieldId;
                if (!deduplicatedPairs.add(pairKey)) {
                    continue;
                }

                double confidence = readDouble(item, "confidence", "score");
                confidence = Math.max(0D, Math.min(1D, confidence));

                FieldMappingSuggestion suggestion = new FieldMappingSuggestion();
                suggestion.setSourceFieldId(sourceFieldId);
                suggestion.setTargetFieldId(targetFieldId);
                suggestion.setConfidence(confidence);
                suggestion.setReason(item.path("reason").asText("AI推荐"));
                suggestions.add(suggestion);
            }

            suggestions.sort((left, right) -> Double.compare(right.getConfidence(), left.getConfidence()));
            return suggestions.size() > 10 ? suggestions.subList(0, 10) : suggestions;
        } catch (Exception e) {
            log.warn("解析LLM字段映射推荐失败，response={}", aiResponse, e);
            return Collections.emptyList();
        }
    }

    private String normalizeJsonResponse(String rawResponse) {
        if (rawResponse == null) {
            return "[]";
        }

        String text = rawResponse.trim();
        text = text.replaceAll("(?s)^```(?:json)?\\s*", "");
        text = text.replaceAll("(?s)\\s*```$", "");

        int arrayStart = text.indexOf('[');
        int arrayEnd = text.lastIndexOf(']');
        if (arrayStart >= 0 && arrayEnd > arrayStart) {
            return text.substring(arrayStart, arrayEnd + 1);
        }

        int objectStart = text.indexOf('{');
        int objectEnd = text.lastIndexOf('}');
        if (objectStart >= 0 && objectEnd > objectStart) {
            return text.substring(objectStart, objectEnd + 1);
        }

        return text;
    }

    private Long readLong(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode fieldNode = node.get(fieldName);
            if (fieldNode == null || fieldNode.isNull()) {
                continue;
            }
            if (fieldNode.isNumber()) {
                return fieldNode.asLong();
            }
            if (fieldNode.isTextual()) {
                try {
                    return Long.valueOf(fieldNode.asText().trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return null;
    }

    private double readDouble(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode fieldNode = node.get(fieldName);
            if (fieldNode == null || fieldNode.isNull()) {
                continue;
            }
            if (fieldNode.isNumber()) {
                return fieldNode.asDouble();
            }
            if (fieldNode.isTextual()) {
                try {
                    return Double.parseDouble(fieldNode.asText().trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 0.5D;
    }

    public static class FieldMappingSuggestion {
        private Long sourceFieldId;
        private Long targetFieldId;
        private Double confidence;
        private String reason;

        public Long getSourceFieldId() {
            return sourceFieldId;
        }

        public void setSourceFieldId(Long sourceFieldId) {
            this.sourceFieldId = sourceFieldId;
        }

        public Long getTargetFieldId() {
            return targetFieldId;
        }

        public void setTargetFieldId(Long targetFieldId) {
            this.targetFieldId = targetFieldId;
        }

        public Double getConfidence() {
            return confidence;
        }

        public void setConfidence(Double confidence) {
            this.confidence = confidence;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }

    /**
     * 保存对话记录
     */
    private void saveConversation(String conversationId, Long configId, String role, String content) {
        AiConversation conversation = new AiConversation();
        conversation.setConversationId(conversationId);
        conversation.setRole(role);
        conversation.setContent(content);
        conversation.setConfigId(configId);

        try {
            conversationMapper.insert(conversation);
            log.debug("保存对话记录: conversationId={}, role={}", conversationId, role);
        } catch (Exception e) {
            log.error("保存对话记录失败", e);
            // 不抛出异常，避免影响主流程
        }
    }
}
