package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改密码请求：登录状态下校验原密码后设置新密码。
 *
 * @author exam
 */
@Data
public class ChangePasswordReq {

    /** 原密码 */
    @NotBlank(message = "请输入原密码")
    private String oldPassword;

    /** 新密码 */
    @NotBlank(message = "请输入新密码")
    @Size(min = 6, max = 20, message = "密码长度需为 6~20 位")
    private String newPassword;
}
