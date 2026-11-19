package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 答疑回复入参。
 *
 * @author exam
 */
@Data
public class DiscussionReplyReq {

    /** 回复内容 */
    @NotBlank(message = "回复内容不能为空")
    private String content;
}
