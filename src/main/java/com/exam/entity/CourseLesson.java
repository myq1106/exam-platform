package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程课时实体，对应表 course_lesson。承载课程的可学习内容（视频 / 图文）。
 *
 * @author exam
 */
@Data
@TableName("course_lesson")
public class CourseLesson implements Serializable {

    /** 课时 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 课程 id */
    private Long courseId;

    /** 关联知识点 / 章节 id */
    private Long knowledgeId;

    /** 课时标题 */
    private String title;

    /** 类型：1 视频 2 图文 */
    private Integer type;

    /** 视频地址（type=1） */
    private String videoUrl;

    /** 图文内容（type=2） */
    private String content;

    /** 视频时长（秒，type=1） */
    private Integer duration;

    /** 排序 */
    private Integer sortOrder;

    /** 状态：1 已发布 0 草稿 */
    private Integer status;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;
}
