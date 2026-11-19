package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * ai-service 个性化推荐响应：选中题目 id + 生成的新题目。
 *
 * @author exam
 */
public record AiRecommendResp(
        @JsonProperty("selected_ids") List<Long> selectedIds,
        @JsonProperty("generated") List<AiGeneratedQuestion> generated) {
}
