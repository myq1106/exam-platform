package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * ai-service 主观题智能评分结果：建议得分 + 评语。
 *
 * @author exam
 */
public record AiSubjectiveGradeResult(
        @JsonProperty("score") BigDecimal score,
        @JsonProperty("comment") String comment) {
}
