package com.exam.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 试卷详情展示对象。
 *
 * @author exam
 */
@Data
public class PaperDetailVO implements Serializable {

    /** 试卷 id */
    private Long id;

    /** 试卷名称 */
    private String paperName;

    /** 创建教师 id */
    private Long teacherId;

    /** 班级 id */
    private Long classId;

    /** 试卷类型：1 练习 2 考试 */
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
    private Integer allowRetake;

    /** 最大作答次数 */
    private Integer maxAttempts;

    /** 总分 */
    private BigDecimal totalScore;

    /** 状态：0 未发布 1 已发布 */
    private Integer status;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /** 题目列表 */
    private List<PaperQuestionVO> questions;
}
