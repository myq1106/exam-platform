package com.exam.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 班级信息修改入参。
 *
 * @author exam
 */
@Data
public class ClassUpdateReq {

    /** 班级 id */
    @NotNull(message = "班级 id 不能为空")
    private Long id;

    /** 班级名称 */
    private String className;

    /** 班级描述 */
    private String description;

    /** 状态：1 正常 0 归档 */
    @Min(value = 0, message = "状态取值只能为 0/1")
    @Max(value = 1, message = "状态取值只能为 0/1")
    private Integer status;
}
