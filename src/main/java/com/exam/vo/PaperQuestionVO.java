package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 试卷题目展示对象（JOIN question 后的题目信息）。
 *
 * @author exam
 */
@Data
public class PaperQuestionVO implements Serializable {

    /** 题目 id */
    private Long questionId;

    /** 题干 */
    private String title;

    /** 题型：1 单选 2 多选 3 简答 */
    private Integer questionType;

    /** 选项 JSON */
    private String options;

    /** 参考答案/解析（学生端脱敏置空） */
    private String standardAnswer;

    /** 该题在本卷的分值 */
    private BigDecimal score;

    /** 题目顺序 */
    private Integer sortOrder;
}
