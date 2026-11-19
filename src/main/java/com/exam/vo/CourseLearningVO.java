package com.exam.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 我的课程学习进度条目。
 *
 * @author exam
 */
@Data
public class CourseLearningVO implements Serializable {

    /** 课程 id */
    private Long courseId;

    /** 课程名称 */
    private String courseName;

    /** 课程简介 */
    private String description;

    /** 封面图 */
    private String cover;

    /** 授课教师姓名 */
    private String teacherName;

    /** 课时总数 */
    private Long lessonCount;

    /** 已完成课时数 */
    private Long completedCount;

    /** 学习进度百分比 0~100 */
    private Integer progressPercent;

    /** 累计学习时长（秒） */
    private Long totalStudySeconds;
}
