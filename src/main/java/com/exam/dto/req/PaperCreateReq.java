package com.exam.dto.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 教师创建试卷（组卷）入参。
 *
 * @author exam
 */
@Data
public class PaperCreateReq {

    /** 试卷名称 */
    @NotBlank(message = "试卷名称不能为空")
    private String paperName;

    /** 发布到的班级 id 集合（可多选） */
    @NotEmpty(message = "请选择发布班级")
    private List<Long> classIds;

    /** 试卷类型：1 练习 2 考试 */
    @NotNull(message = "试卷类型不能为空")
    @Min(value = 1, message = "试卷类型取值只能为 1/2")
    @Max(value = 2, message = "试卷类型取值只能为 1/2")
    private Integer paperType;

    /** 开放时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    /** 截止时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /** 限时分钟 */
    private Integer limitMinutes;

    /** 是否允许重考：0 否 1 是 */
    @NotNull(message = "是否允许重考不能为空")
    @Min(value = 0, message = "是否允许重考取值只能为 0/1")
    @Max(value = 1, message = "是否允许重考取值只能为 0/1")
    private Integer allowRetake;

    /** 题目列表 */
    @Valid
    @NotEmpty(message = "试卷题目不能为空")
    private List<QuestionItem> questions;

    /**
     * 试卷题目项：题目 id + 该题分值。
     */
    @Data
    public static class QuestionItem {

        /** 题目 id */
        @NotNull(message = "题目 id 不能为空")
        private Long questionId;

        /** 该题在本卷的分值 */
        @NotNull(message = "题目分值不能为空")
        @DecimalMin(value = "0", message = "题目分值不能小于 0")
        private BigDecimal score;
    }
}
