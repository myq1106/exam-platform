package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 系统公告入参。
 *
 * @author exam
 */
@Data
public class BroadcastReq {

    /** 公告标题 */
    @NotBlank(message = "公告标题不能为空")
    private String title;

    /** 公告内容 */
    @NotBlank(message = "公告内容不能为空")
    private String content;

    /** 接收角色标识，为空表示全体用户 */
    private String roleKey;
}
