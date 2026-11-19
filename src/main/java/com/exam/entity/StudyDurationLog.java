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
 * 学习时长流水实体，对应表 study_duration_log。用于按日统计学习时长。
 *
 * @author exam
 */
@Data
@TableName("study_duration_log")
public class StudyDurationLog implements Serializable {

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 课程 id */
    private Long courseId;

    /** 课时 id */
    private Long lessonId;

    /** 本次学习时长（秒） */
    private Integer durationSeconds;

    /** 学习日期 */
    private LocalDate studyDate;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
