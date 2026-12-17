package com.exam.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 答题记录详情展示对象（含逐题明细）。
 *
 * @author exam
 */
@Data
public class AnswerDetailVO implements Serializable {

    /** 答题记录 id */
    private Long id;

    /** 试卷 id */
    private Long paperId;

    /** 试卷名称 */
    private String paperName;

    /** 学生 id */
    private Long studentId;

    /** 学生姓名 */
    private String studentName;

    /** 学生账号 */
    private String studentUsername;

    /** 总分 */
    private BigDecimal totalScore;

    /** 客观题得分 */
    private BigDecimal objectiveScore;

    /** 主观题得分 */
    private BigDecimal subjectiveScore;

    /** 状态：0 待批阅 1 已完成 */
    private Integer status;

    /** 交卷时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime submitTime;

    /** 批阅完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime gradedTime;

    /** 考试中切屏 / 失焦次数 */
    private Integer switchCount;

    /** 是否因违规被强制交卷：0 否 1 是 */
    private Integer autoSubmit;

    /** 逐题明细 */
    private List<AnswerQuestionVO> questions;
}
