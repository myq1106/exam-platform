package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 逐题作答明细展示对象（JOIN question 后的题目信息）。
 *
 * @author exam
 */
@Data
public class AnswerQuestionVO implements Serializable {

    /** 作答明细 id（exam_answer.id） */
    private Long id;

    /** 题目 id */
    private Long questionId;

    /** 题干 */
    private String title;

    /** 题型：1 单选 2 多选 3 简答 */
    private Integer questionType;

    /** 选项 JSON */
    private String options;

    /** 参考答案/解析（学生端对未批阅主观题脱敏置空） */
    private String standardAnswer;

    /** 学生作答 */
    private String answer;

    /** 该题满分 */
    private BigDecimal fullScore;

    /** 该题得分 */
    private BigDecimal score;

    /** 客观题判定：1 对 0 错，主观题为 null */
    private Integer isCorrect;

    /** 判分状态：0 未判 1 已判 */
    private Integer status;

    /** 教师/AI 批阅评语（主观题） */
    private String comment;

    /** 题目顺序 */
    private Integer sortOrder;
}
