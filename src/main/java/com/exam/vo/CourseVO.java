package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程视图对象。
 *
 * @author exam
 */
@Data
public class CourseVO implements Serializable {

    /** 课程 id */
    private Long id;

    /** 课程名称 */
    private String name;

    /** 课程简介 */
    private String description;

    /** 教师 id */
    private Long teacherId;

    /** 教师姓名 */
    private String teacherName;

    /** 封面 */
    private String cover;

    /** 状态 */
    private Integer status;

    /** 章节数量 */
    private Long chapterCount;

    /** 章节列表 */
    private List<KnowledgePointVO> chapters;

    /** 关联班级 id 集合（为空表示全校公开课） */
    private List<Long> classIds;

    /** 关联班级名称集合 */
    private List<String> classNames;

    /** 创建时间 */
    private LocalDateTime createTime;
}
