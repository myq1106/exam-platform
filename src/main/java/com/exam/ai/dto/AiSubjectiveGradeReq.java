package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * ai-service 主观题智能评分请求。
 *
 * @author exam
 */
public record AiSubjectiveGradeReq(
        @JsonProperty("items") List<AiSubjectiveGradeItem> items) {
}
