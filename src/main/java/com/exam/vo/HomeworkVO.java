package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 作业视图对象（按角色填充不同字段）。
 *
 * @author exam
 */
@Data
public class HomeworkVO implements Serializable {

    /** 作业 id */
    private Long id;

    /** 标题 */
    private String title;

    /** 作业要求 */
    private String content;

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 教师 id */
    private Long teacherId;

    /** 教师姓名 */
    private String teacherName;

    /** 截止时间 */
    private LocalDateTime deadline;

    /** 满分 */
    private BigDecimal totalScore;

    /** 状态：0 草稿 1 已发布 2 已截止 */
    private Integer status;

    /** 已提交人数 */
    private Long submissionCount;

    /** 班级人数 */
    private Long studentCount;

    /** 当前学生的提交记录 */
    private HomeworkSubmissionVO mySubmission;

    /** 创建时间 */
    private LocalDateTime createTime;
}
