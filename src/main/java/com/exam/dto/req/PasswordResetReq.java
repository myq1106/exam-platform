package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 重置密码入参。
 *
 * @author exam
 */
@Data
public class PasswordResetReq {

    /** 新密码 */
    @NotBlank(message = "新密码不能为空")
    private String password;
}
