package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * ai-service 生成的新题目（与 FastAPI 侧 {@code GeneratedQuestion} 对齐，字段为 snake_case）。
 *
 * @author exam
 */
public record AiGeneratedQuestion(
        @JsonProperty("question_type") Integer questionType,
        @JsonProperty("difficulty") Integer difficulty,
        @JsonProperty("knowledge_id") Long knowledgeId,
        @JsonProperty("knowledge_name") String knowledgeName,
        @JsonProperty("title") String title,
        @JsonProperty("options") String options,
        @JsonProperty("standard_answer") String standardAnswer,
        @JsonProperty("analysis") String analysis,
        @JsonProperty("score") BigDecimal score) {
}
