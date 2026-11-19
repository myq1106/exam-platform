package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * 发送给 ai-service 的智能组卷请求（与 FastAPI 侧 {@code PaperPlanReq} 对齐）。
 *
 * @author exam
 */
public record AiPaperRequest(
        @JsonProperty("questions") List<AiQuestion> questions,
        @JsonProperty("single_count") int singleCount,
        @JsonProperty("multiple_count") int multipleCount,
        @JsonProperty("subjective_count") int subjectiveCount) {
}
