package com.exam.dto.req;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 教师/学生注册入参，手机号与邮箱可选绑定。
 *
 * @author exam
 */
@Data
public class RegisterReq {

    /** 账号 */
    @NotBlank(message = "请输入账号")
    @Pattern(regexp = "^[a-zA-Z0-9_]{4,20}$", message = "账号需为 4~20 位字母、数字或下划线")
    private String username;

    /** 密码 */
    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 20, message = "密码长度需为 6~20 位")
    private String password;

    /** 真实姓名 */
    @NotBlank(message = "请输入真实姓名")
    private String realName;

    /** 注册角色：TEACHER / STUDENT */
    @NotBlank(message = "请选择注册身份")
    private String roleKey;

    /** 手机号（选填） */
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /** 邮箱（选填） */
    @Email(message = "邮箱格式不正确")
    private String email;
}
