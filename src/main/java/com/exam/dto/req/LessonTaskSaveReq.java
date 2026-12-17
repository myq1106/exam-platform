package com.exam.dto.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 课时学习任务保存入参。
 *
 * @author exam
 */
@Data
public class LessonTaskSaveReq {

    /** 任务 id，为空表示新增 */
    private Long id;

    /** 课程 id */
    @NotNull(message = "课程不能为空")
    private Long courseId;

    /** 课时 id */
    @NotNull(message = "课时不能为空")
    private Long lessonId;

    /** 是否必修：1 必修 0 选学 */
    private Integer required;

    /** 建议学习时长（分钟） */
    private Integer suggestMinutes;

    /** 截止时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;

    /** 排序 */
    private Integer sortOrder;
}
