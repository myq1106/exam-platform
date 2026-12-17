package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程课时视图对象（学生视角额外携带学习进度）。
 *
 * @author exam
 */
@Data
public class CourseLessonVO implements Serializable {

    /** 课时 id */
    private Long id;

    /** 课程 id */
    private Long courseId;

    /** 关联知识点 / 章节 id */
    private Long knowledgeId;

    /** 课时标题 */
    private String title;

    /** 类型：1 视频 2 图文 */
    private Integer type;

    /** 视频地址 */
    private String videoUrl;

    /** 图文内容 */
    private String content;

    /** 视频时长（秒） */
    private Integer duration;

    /** 排序 */
    private Integer sortOrder;

    /** 状态 */
    private Integer status;

    /** 学习进度 0~100（学生视角） */
    private Integer progress;

    /** 上次播放位置（秒，学生视角，用于断点续播） */
    private Integer positionSeconds;

    /** 是否已完成（学生视角） */
    private Boolean completed;

    /** 最近学习时间（学生视角） */
    private LocalDateTime lastStudyTime;
}
