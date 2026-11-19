package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 班级添加学生入参（按账号添加）。
 *
 * @author exam
 */
@Data
public class ClassAddStudentReq {

    /** 学生账号 */
    @NotBlank(message = "学生账号不能为空")
    private String username;
}
