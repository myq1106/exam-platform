package com.exam.dto.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 考试安排修改入参：调整名称、开放时间、限时与重考次数。
 *
 * @author exam
 */
@Data
public class PaperUpdateReq {

    /** 试卷 id */
    @NotNull(message = "试卷 id 不能为空")
    private Long id;

    /** 试卷名称 */
    private String paperName;

    /** 试卷类型：1 练习 2 考试 */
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
    @Min(value = 1, message = "限时分钟必须大于 0")
    private Integer limitMinutes;

    /** 是否允许重考：0 否 1 是 */
    @Min(value = 0, message = "是否允许重考取值只能为 0/1")
    @Max(value = 1, message = "是否允许重考取值只能为 0/1")
    private Integer allowRetake;

    /** 最大作答次数 */
    @Min(value = 1, message = "最大作答次数至少为 1")
    @Max(value = 99, message = "最大作答次数最多为 99")
    private Integer maxAttempts;

    /** 发布到的班级 id 集合（不传表示不修改） */
    private List<Long> classIds;
}
