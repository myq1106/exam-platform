package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学习进度实体，对应表 learning_progress。记录用户对某个课时的学习进度。
 *
 * @author exam
 */
@Data
@TableName("learning_progress")
public class LearningProgress implements Serializable {

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 课程 id */
    private Long courseId;

    /** 课时 id */
    private Long lessonId;

    /** 学习进度 0~100 */
    private Integer progress;

    /** 状态：0 未开始 1 学习中 2 已完成 */
    private Integer status;

    /** 上次播放位置（秒），用于视频断点续播 */
    private Integer positionSeconds;

    /** 最近学习时间 */
    private LocalDateTime lastStudyTime;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
