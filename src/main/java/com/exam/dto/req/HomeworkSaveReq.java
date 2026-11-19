package com.exam.dto.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 作业新增/修改入参。
 *
 * @author exam
 */
@Data
public class HomeworkSaveReq {

    /** 作业 id（修改时必填） */
    private Long id;

    /** 作业标题 */
    @NotBlank(message = "作业标题不能为空")
    private String title;

    /** 作业要求 */
    private String content;

    /** 发布班级 id */
    @NotNull(message = "请选择发布班级")
    private Long classId;

    /** 截止时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;

    /** 满分 */
    @DecimalMin(value = "1", message = "满分必须大于 0")
    private BigDecimal totalScore;

    /** 状态：0 草稿 1 已发布 */
    @Min(value = 0, message = "状态取值只能为 0/1")
    @Max(value = 1, message = "状态取值只能为 0/1")
    private Integer status;
}
