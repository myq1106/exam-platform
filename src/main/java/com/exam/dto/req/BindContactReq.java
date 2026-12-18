package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 绑定手机号/邮箱请求：验证码校验通过后写入当前账号。
 *
 * @author exam
 */
@Data
public class BindContactReq {

    /** 绑定方式：SMS 手机号 / EMAIL 邮箱 */
    @NotBlank(message = "请选择绑定方式")
    private String channel;

    /** 待绑定的手机号或邮箱 */
    @NotBlank(message = "请输入手机号或邮箱")
    private String target;

    /** 验证码 */
    @NotBlank(message = "请输入验证码")
    private String code;
}
