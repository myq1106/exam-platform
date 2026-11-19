package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * ai-service 主观题智能评分响应（与请求顺序一一对应）。
 *
 * @author exam
 */
public record AiSubjectiveGradeResp(
        @JsonProperty("results") List<AiSubjectiveGradeResult> results) {
}
