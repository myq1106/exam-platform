package com.exam.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 题目审核入参（管理员审核）。
 *
 * @author exam
 */
@Data
public class QuestionReviewReq {

    /** 审核状态：1 已审核 0 驳回/待审核 */
    @NotNull(message = "审核状态不能为空")
    @Min(value = 0, message = "审核状态取值只能为 0/1")
    @Max(value = 1, message = "审核状态取值只能为 0/1")
    private Integer reviewStatus;
}
