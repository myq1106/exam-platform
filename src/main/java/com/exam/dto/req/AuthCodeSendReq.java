package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发送手机/邮箱验证码入参。
 *
 * @author exam
 */
@Data
public class AuthCodeSendReq {

    /** 验证方式：SMS 手机号 / EMAIL 邮箱 */
    @NotBlank(message = "请选择验证方式")
    private String channel;

    /** 手机号或邮箱 */
    @NotBlank(message = "请输入手机号或邮箱")
    private String target;

    /** 场景：LOGIN 验证码登录 / RESET 找回密码 */
    @NotBlank(message = "验证场景不能为空")
    private String scene;

    /** 账号，找回密码场景必填 */
    private String username;
}
