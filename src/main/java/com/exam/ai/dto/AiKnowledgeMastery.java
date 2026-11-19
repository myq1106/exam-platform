package com.exam.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * 学情报告中的知识点掌握度项。
 *
 * @author exam
 */
public record AiKnowledgeMastery(
        @JsonProperty("name") String name,
        @JsonProperty("mastery_rate") BigDecimal masteryRate) {
}
