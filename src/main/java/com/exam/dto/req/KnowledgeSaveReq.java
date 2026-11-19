package com.exam.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 知识点新增/修改入参。
 *
 * @author exam
 */
@Data
public class KnowledgeSaveReq {

    /** 知识点 id（修改时必填） */
    private Long id;

    /** 知识点名称 */
    @NotBlank(message = "知识点名称不能为空")
    private String name;

    /** 所属课程 id */
    private Long courseId;

    /** 父知识点 id，支持层级 */
    private Long parentId;

    /** 章节排序 */
    private Integer sortOrder;

    /** 难度 1~5 */
    @Min(value = 1, message = "难度取值只能为 1~5")
    @Max(value = 5, message = "难度取值只能为 1~5")
    private Integer difficulty;

    /** 章节说明 */
    private String description;
}
