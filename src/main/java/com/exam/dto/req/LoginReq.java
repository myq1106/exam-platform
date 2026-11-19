package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录请求入参。
 *
 * @author exam
 */
@Data
public class LoginReq {

    /** 登录账号：账号 / 手机号 / 邮箱 */
    @NotBlank(message = "用户名不能为空")
    private String username;

    /** 密码 */
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 图形验证码标识 */
    private String captchaId;

    /** 图形验证码 */
    private String captchaCode;
}
