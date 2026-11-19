package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * ai-service 生成题目响应。
 *
 * @author exam
 */
public record AiGenerateQuestionsResp(
        @JsonProperty("generated") List<AiGeneratedQuestion> generated) {
}
