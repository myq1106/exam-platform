package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 主观题（AI/人工）批阅结果展示对象。
 *
 * @author exam
 */
@Data
public class SubjectiveGradeVO implements Serializable {

    /** 作答明细 id（exam_answer.id） */
    private Long answerId;

    /** 题目 id */
    private Long questionId;

    /** 题干 */
    private String title;

    /** 学生作答 */
    private String studentAnswer;

    /** 该题满分 */
    private BigDecimal fullScore;

    /** 得分 */
    private BigDecimal score;

    /** 评语 */
    private String comment;
}
