package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * ai-service 学情诊断报告响应。
 *
 * @author exam
 */
public record AiLearningReportResp(
        @JsonProperty("report") String report) {
}
