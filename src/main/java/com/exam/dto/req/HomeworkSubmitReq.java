package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 学生提交作业入参。
 *
 * @author exam
 */
@Data
public class HomeworkSubmitReq {

    /** 作答内容 */
    @NotBlank(message = "作答内容不能为空")
    private String content;

    /** 附件 URL（可选） */
    private String attachmentUrl;
}
