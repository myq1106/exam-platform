package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * ai-service 主观题智能评分请求中的单个待评题。
 *
 * @author exam
 */
public record AiSubjectiveGradeItem(
        @JsonProperty("title") String title,
        @JsonProperty("standard_answer") String standardAnswer,
        @JsonProperty("student_answer") String studentAnswer,
        @JsonProperty("full_score") BigDecimal fullScore) {
}
