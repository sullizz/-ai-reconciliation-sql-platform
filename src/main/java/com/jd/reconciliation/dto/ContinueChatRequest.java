package com.jd.reconciliation.dto;

import javax.validation.constraints.NotBlank;

/**
 * 继续对话请求DTO
 *
 * @author reconciliation-platform
 */
public class ContinueChatRequest {

    /**
     * 会话ID
     */
    @NotBlank(message = "会话ID不能为空")
    private String conversationId;

    /**
     * 用户消息
     */
    @NotBlank(message = "消息内容不能为空")
    private String userMessage;

    // Getters and Setters

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public String getUserMessage() {
        return userMessage;
    }

    public void setUserMessage(String userMessage) {
        this.userMessage = userMessage;
    }
}
