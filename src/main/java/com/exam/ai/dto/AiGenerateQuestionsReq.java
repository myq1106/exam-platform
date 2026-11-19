package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * ai-service 生成题目请求：按题型/知识点/难度生成指定数量新题。
 *
 * @author exam
 */
public record AiGenerateQuestionsReq(
        @JsonProperty("question_type") Integer questionType,
        @JsonProperty("count") Integer count,
        @JsonProperty("knowledge_id") Long knowledgeId,
        @JsonProperty("knowledge_name") String knowledgeName,
        @JsonProperty("difficulty") Integer difficulty) {
}
