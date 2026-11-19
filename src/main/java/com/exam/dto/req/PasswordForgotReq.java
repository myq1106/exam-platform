package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 忘记密码请求：账号绑定的手机号/邮箱验证码校验通过后重置密码。
 *
 * @author exam
 */
@Data
public class PasswordForgotReq {

    /** 账号 */
    @NotBlank(message = "请输入账号")
    private String username;

    /** 验证方式：SMS 手机号 / EMAIL 邮箱 */
    @NotBlank(message = "请选择验证方式")
    private String channel;

    /** 账号绑定的手机号或邮箱 */
    @NotBlank(message = "请输入手机号或邮箱")
    private String target;

    /** 验证码 */
    @NotBlank(message = "请输入验证码")
    private String code;

    /** 新密码 */
    @NotBlank(message = "请输入新密码")
    @Size(min = 6, max = 20, message = "密码长度需为 6~20 位")
    private String newPassword;
}
