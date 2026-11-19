package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * 发送给 ai-service 的候选题目（与 FastAPI 侧 {@code Question} 结构对齐，字段为 snake_case）。
 *
 * @author exam
 */
public record AiQuestion(
        @JsonProperty("id") Long id,
        @JsonProperty("question_type") Integer questionType,
        @JsonProperty("difficulty") Integer difficulty,
        @JsonProperty("knowledge_id") Long knowledgeId,
        @JsonProperty("knowledge_name") String knowledgeName,
        @JsonProperty("title") String title,
        @JsonProperty("score") BigDecimal score) {
}
