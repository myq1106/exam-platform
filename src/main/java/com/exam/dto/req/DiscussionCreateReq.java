package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发布答疑主题入参。
 *
 * @author exam
 */
@Data
public class DiscussionCreateReq {

    /** 标题 */
    @NotBlank(message = "标题不能为空")
    private String title;

    /** 内容 */
    @NotBlank(message = "内容不能为空")
    private String content;

    /** 关联课程 id（可选） */
    private Long courseId;
}
