package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 课程学习详情（含课时列表与总体进度）。
 *
 * @author exam
 */
@Data
public class CourseLearningDetailVO implements Serializable {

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

    /** 课时列表 */
    private List<CourseLessonVO> lessons;
}
