package com.exam.dto.req;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * AI 批量生成题目入参：可一次指定多个题型的生成数量。
 *
 * @author exam
 */
@Data
public class AiBatchGenerateReq {

    /** 生成任务列表 */
    @NotEmpty(message = "请至少配置一个生成任务")
    @Valid
    private List<Item> items;

    /**
     * 单个生成任务。
     */
    @Data
    public static class Item {

        /** 题型：1 单选 2 多选 3 简答 */
        @NotNull(message = "题型不能为空")
        @Min(value = 1, message = "题型取值只能为 1/2/3")
        @Max(value = 3, message = "题型取值只能为 1/2/3")
        private Integer questionType;

        /** 生成数量 */
        @NotNull(message = "生成数量不能为空")
        @Min(value = 1, message = "生成数量至少为 1")
        @Max(value = 20, message = "单次最多生成 20 道")
        private Integer count;

        /** 知识点 id（可选） */
        private Long knowledgeId;

        /** 难度（可选） */
        @Min(value = 1, message = "难度取值只能为 1~5")
        @Max(value = 5, message = "难度取值只能为 1~5")
        private Integer difficulty;
    }
}
