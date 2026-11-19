package com.exam.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 课程新增/修改入参。
 *
 * @author exam
 */
@Data
public class CourseSaveReq {

    /** 课程 id（修改时必填） */
    private Long id;

    /** 课程名称 */
    @NotBlank(message = "课程名称不能为空")
    private String name;

    /** 课程简介 */
    private String description;

    /** 封面图 URL */
    private String cover;

    /** 状态：1 已发布 0 未发布 */
    @Min(value = 0, message = "状态取值只能为 0/1")
    @Max(value = 1, message = "状态取值只能为 0/1")
    private Integer status;

    /** 修读该课程的班级 id 集合（为空表示全校公开课） */
    private List<Long> classIds;
}
