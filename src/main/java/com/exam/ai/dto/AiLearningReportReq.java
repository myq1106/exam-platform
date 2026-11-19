package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

/**
 * ai-service 学情诊断报告请求。
 *
 * @author exam
 */
public record AiLearningReportReq(
        @JsonProperty("student_name") String studentName,
        @JsonProperty("avg_score") BigDecimal avgScore,
        @JsonProperty("pass_rate") BigDecimal passRate,
        @JsonProperty("attempt_count") Integer attemptCount,
        @JsonProperty("knowledge_mastery") List<AiKnowledgeMastery> knowledgeMastery) {
}
