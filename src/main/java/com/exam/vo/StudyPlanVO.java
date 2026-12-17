package com.exam.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 学习计划展示对象（含当天实际学习时长与完成度）。
 *
 * @author exam
 */
@Data
public class StudyPlanVO implements Serializable {

    /** 计划 id */
    private Long id;

    /** 计划日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate planDate;

    /** 目标学习时长（分钟） */
    private Integer targetMinutes;

    /** 计划备注 */
    private String remark;

    /** 当天实际学习时长（分钟） */
    private Integer studiedMinutes;

    /** 完成度百分比 0~100 */
    private Integer progressPercent;

    /** 是否达成目标 */
    private Boolean achieved;
}
