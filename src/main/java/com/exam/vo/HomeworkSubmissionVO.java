package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 作业提交视图对象。
 *
 * @author exam
 */
@Data
public class HomeworkSubmissionVO implements Serializable {

    /** 提交 id */
    private Long id;

    /** 作业 id */
    private Long homeworkId;

    /** 学生 id */
    private Long studentId;

    /** 学生账号 */
    private String username;

    /** 学生姓名 */
    private String realName;

    /** 作答内容 */
    private String content;

    /** 附件 URL */
    private String attachmentUrl;

    /** 得分 */
    private BigDecimal score;

    /** 评语 */
    private String comment;

    /** 状态：0 待批改 1 已批改 */
    private Integer status;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 批改时间 */
    private LocalDateTime gradeTime;
}
