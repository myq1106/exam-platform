package com.exam.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课时学习任务展示对象。
 *
 * @author exam
 */
@Data
public class LessonTaskVO implements Serializable {

    /** 任务 id */
    private Long id;

    /** 课程 id */
    private Long courseId;

    /** 课时 id */
    private Long lessonId;

    /** 课时标题 */
    private String lessonTitle;

    /** 是否必修：1 必修 0 选学 */
    private Integer required;

    /** 建议学习时长（分钟） */
    private Integer suggestMinutes;

    /** 截止时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;

    /** 排序 */
    private Integer sortOrder;

    /** 学习进度 0~100（学生视角） */
    private Integer progress;

    /** 是否已完成（学生视角） */
    private Boolean completed;
}
