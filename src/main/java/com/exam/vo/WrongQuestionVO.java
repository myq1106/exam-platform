package com.exam.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 错题本展示对象（学生做错的客观题，按题目聚合）。
 *
 * @author exam
 */
@Data
public class WrongQuestionVO implements Serializable {

    /** 题目 id */
    private Long questionId;

    /** 题干 */
    private String title;

    /** 题型：1 单选 2 多选 3 简答 */
    private Integer questionType;

    /** 选项 JSON */
    private String options;

    /** 参考答案 */
    private String standardAnswer;

    /** 难度 1~5 */
    private Integer difficulty;

    /** 知识点 id */
    private Long knowledgeId;

    /** 知识点名称 */
    private String knowledgeName;

    /** 最近一次错误作答 */
    private String wrongAnswer;

    /** 错误次数 */
    private Integer wrongCount;

    /** 最近答错时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastWrongTime;
}
