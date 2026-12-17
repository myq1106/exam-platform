package com.exam.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 学习进度上报入参（学生）。
 *
 * @author exam
 */
@Data
public class LearningProgressReq {

    /** 课时 id */
    @NotNull(message = "课时 id 不能为空")
    private Long lessonId;

    /** 学习进度 0~100 */
    @Min(value = 0, message = "进度不能小于 0")
    @Max(value = 100, message = "进度不能大于 100")
    private Integer progress;

    /** 本次学习时长（秒） */
    @Min(value = 0, message = "学习时长不能为负")
    private Integer watchedSeconds;

    /** 当前播放位置（秒），用于断点续播 */
    @Min(value = 0, message = "播放位置不能为负")
    private Integer positionSeconds;
}
