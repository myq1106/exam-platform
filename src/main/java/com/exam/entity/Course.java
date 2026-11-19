package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程实体，对应表 course。
 *
 * @author exam
 */
@Data
@TableName("course")
public class Course implements Serializable {

    /** 课程 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 课程名称 */
    private String name;

    /** 课程简介 */
    private String description;

    /** 任课教师 id */
    private Long teacherId;

    /** 封面图 URL */
    private String cover;

    /** 状态：1 已发布 0 未发布 */
    private Integer status;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;
}
