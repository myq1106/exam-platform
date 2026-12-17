package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学生学习计划实体，对应表 study_plan。每个学生每天一条计划（目标学习分钟数）。
 *
 * @author exam
 */
@Data
@TableName("study_plan")
public class StudyPlan implements Serializable {

    /** 计划 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 学生 id（sys_user.id） */
    private Long userId;

    /** 计划日期 */
    private LocalDate planDate;

    /** 目标学习时长（分钟） */
    private Integer targetMinutes;

    /** 计划备注 */
    private String remark;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
