package com.exam.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 学习计划保存入参（按天设置目标学习时长）。
 *
 * @author exam
 */
@Data
public class StudyPlanSaveReq {

    /** 目标学习时长（分钟） */
    @NotNull(message = "目标时长不能为空")
    @Min(value = 0, message = "目标时长不能为负数")
    @Max(value = 1440, message = "目标时长不能超过 1440 分钟")
    private Integer targetMinutes;

    /** 计划备注 */
    private String remark;
}
