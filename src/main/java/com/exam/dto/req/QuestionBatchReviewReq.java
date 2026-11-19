package com.exam.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 批量审核题目入参。
 *
 * @author exam
 */
@Data
public class QuestionBatchReviewReq {

    /** 题目 id 列表 */
    @NotEmpty(message = "请选择要审核的题目")
    private List<Long> ids;

    /** 审核结果：0 驳回 1 通过 */
    @NotNull(message = "审核结果不能为空")
    @Min(value = 0, message = "审核结果取值只能为 0/1")
    @Max(value = 1, message = "审核结果取值只能为 0/1")
    private Integer reviewStatus;
}
