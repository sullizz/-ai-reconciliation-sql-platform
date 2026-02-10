package com.jd.reconciliation.dto;

/**
 * 生成SQL响应DTO
 *
 * @author reconciliation-platform
 */
public class GenerateSqlResponse {

    /**
     * 会话ID
     */
    private String conversationId;

    /**
     * 生成的SQL
     */
    private String sql;

    /**
     * 是否完成
     */
    private Boolean isComplete;

    /**
     * 是否有问题
     */
    private Boolean hasQuestion;

    /**
     * AI的问题
     */
    private String question;

    /**
     * 建议
     */
    private java.util.List<String> suggestions;

    // Getters and Setters

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public String getSql() {
        return sql;
    }

    public void setSql(String sql) {
        this.sql = sql;
    }

    public Boolean getIsComplete() {
        return isComplete;
    }

    public void setIsComplete(Boolean isComplete) {
        this.isComplete = isComplete;
    }

    public Boolean getHasQuestion() {
        return hasQuestion;
    }

    public void setHasQuestion(Boolean hasQuestion) {
        this.hasQuestion = hasQuestion;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public java.util.List<String> getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(java.util.List<String> suggestions) {
        this.suggestions = suggestions;
    }
}
