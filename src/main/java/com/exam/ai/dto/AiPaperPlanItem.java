package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * ai-service 组卷方案中的单条记录。
 *
 * @author exam
 */
public record AiPaperPlanItem(
        @JsonProperty("question_id") Long questionId,
        @JsonProperty("question_type") Integer questionType,
        @JsonProperty("score") BigDecimal score) {
}
