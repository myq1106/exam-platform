package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * ai-service 组卷响应：组卷方案 + 生成的新题目。
 *
 * @author exam
 */
public record AiGeneratePaperResp(
        @JsonProperty("plan") List<AiPaperPlanItem> plan,
        @JsonProperty("generated") List<AiGeneratedQuestion> generated) {
}
