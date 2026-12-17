package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课时学习任务实体，对应表 lesson_task。教师为课时设置必修/选学、建议时长与截止时间。
 *
 * @author exam
 */
@Data
@TableName("lesson_task")
public class LessonTask implements Serializable {

    /** 任务 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 课程 id */
    private Long courseId;

    /** 课时 id（course_lesson.id） */
    private Long lessonId;

    /** 是否必修：1 必修 0 选学 */
    private Integer required;

    /** 建议学习时长（分钟） */
    private Integer suggestMinutes;

    /** 截止时间 */
    private LocalDateTime deadline;

    /** 排序 */
    private Integer sortOrder;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;
}
