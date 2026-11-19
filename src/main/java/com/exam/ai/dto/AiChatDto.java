package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * AI 助手对话请求与响应。
 *
 * @author exam
 */
public final class AiChatDto {

    private AiChatDto() {
    }

    /** 单条对话消息，仅允许 user / assistant。 */
    public record Message(String role, String content) {
    }

    /** 发送给 ai-service 的多轮对话请求。 */
    public record Request(List<Message> messages,
                          String role,
                          @JsonProperty("user_name") String userName) {
    }

    /** AI 助手文本回答。 */
    public record Response(String reply) {
    }
}
