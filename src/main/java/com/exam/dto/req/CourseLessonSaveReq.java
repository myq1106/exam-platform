package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 课程课时新增/修改入参（教师 / 管理员）。
 *
 * @author exam
 */
@Data
public class CourseLessonSaveReq {

    /** 课时 id（修改时必填） */
    private Long id;

    /** 课程 id */
    @NotNull(message = "课程 id 不能为空")
    private Long courseId;

    /** 关联知识点 / 章节 id */
    private Long knowledgeId;

    /** 课时标题 */
    @NotBlank(message = "课时标题不能为空")
    private String title;

    /** 类型：1 视频 2 图文 */
    @NotNull(message = "课时类型不能为空")
    private Integer type;

    /** 视频地址 */
    private String videoUrl;

    /** 图文内容 */
    private String content;

    /** 视频时长（秒） */
    private Integer duration;

    /** 排序 */
    private Integer sortOrder;

    /** 状态：1 已发布 0 草稿 */
    private Integer status;
}
