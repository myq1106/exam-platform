package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * 个性化推荐请求（与 FastAPI 侧 {@code RecommendReq} 结构对齐，字段为 snake_case）。
 *
 * @author exam
 */
public record AiRecommendRequest(
        @JsonProperty("questions") List<AiQuestion> questions,
        @JsonProperty("weak_knowledge_ids") List<Long> weakKnowledgeIds,
        @JsonProperty("count") int count) {
}
