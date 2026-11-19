package com.exam.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 学生自主练习出卷入参（章节练习）。
 *
 * @author exam
 */
@Data
public class PracticeReq {

    /** 知识点 id（章节）；为空表示不限 */
    private Long knowledgeId;

    /** 题目数量 */
    @Min(value = 1, message = "题目数量至少为 1")
    @Max(value = 50, message = "题目数量最多为 50")
    private Integer count = 10;

    /** 难度（可选） */
    @Min(value = 1, message = "难度取值只能为 1~5")
    @Max(value = 5, message = "难度取值只能为 1~5")
    private Integer difficulty;
}
