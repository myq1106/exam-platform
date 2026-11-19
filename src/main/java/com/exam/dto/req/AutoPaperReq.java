package com.exam.dto.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 智能组卷入参：按题型数量 + 知识点/难度筛选，从已审核题库中随机抽题组卷。
 *
 * @author exam
 */
@Data
public class AutoPaperReq {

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
    @Min(value = 1, message = "限时分钟必须大于 0")
    private Integer limitMinutes;

    /** 是否允许重考：0 否 1 是 */
    @NotNull(message = "是否允许重考不能为空")
    @Min(value = 0, message = "是否允许重考取值只能为 0/1")
    @Max(value = 1, message = "是否允许重考取值只能为 0/1")
    private Integer allowRetake;

    /** 知识点范围（可选，为空表示不限） */
    private List<Long> knowledgeIds;

    /** 难度（可选，1~5） */
    @Min(value = 1, message = "难度取值只能为 1~5")
    @Max(value = 5, message = "难度取值只能为 1~5")
    private Integer difficulty;

    /** 单选题数量 */
    @Min(value = 0, message = "单选题数量不能小于 0")
    private Integer singleCount = 0;

    /** 多选题数量 */
    @Min(value = 0, message = "多选题数量不能小于 0")
    private Integer multipleCount = 0;

    /** 简答题数量 */
    @Min(value = 0, message = "简答题数量不能小于 0")
    private Integer subjectiveCount = 0;
}
