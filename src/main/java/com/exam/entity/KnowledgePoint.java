package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 知识点实体，对应表 knowledge_point。
 *
 * @author exam
 */
@Data
@TableName("knowledge_point")
public class KnowledgePoint implements Serializable {

    /** 知识点 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属课程 id */
    private Long courseId;

    /** 知识点名称 */
    private String name;

    /** 父知识点 id，支持层级 */
    private Long parentId;

    /** 章节排序 */
    private Integer sortOrder;

    /** 难度 1~5 */
    private Integer difficulty;

    /** 章节说明 */
    private String description;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
