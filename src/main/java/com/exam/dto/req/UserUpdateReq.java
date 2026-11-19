package com.exam.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 用户信息修改入参。
 *
 * @author exam
 */
@Data
public class UserUpdateReq {

    /** 用户 id */
    @NotNull(message = "用户 id 不能为空")
    private Long id;

    /** 真实姓名 */
    private String realName;

    /** 手机号 */
    private String phone;

    /** 邮箱 */
    private String email;

    /** 状态：1 正常 0 禁用 */
    private Integer status;
}
