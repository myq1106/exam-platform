package com.exam.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 知识点 / 章节视图对象。
 *
 * @author exam
 */
@Data
public class KnowledgePointVO implements Serializable {

    /** 知识点 id */
    private Long id;

    /** 课程 id */
    private Long courseId;

    /** 名称 */
    private String name;

    /** 父知识点 id */
    private Long parentId;

    /** 排序 */
    private Integer sortOrder;

    /** 难度 */
    private Integer difficulty;

    /** 说明 */
    private String description;

    /** 关联题目数量 */
    private Long questionCount;
}
