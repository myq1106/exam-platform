package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 作业实体，对应表 homework。
 *
 * @author exam
 */
@Data
@TableName("homework")
public class Homework implements Serializable {

    /** 作业 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 作业标题 */
    private String title;

    /** 作业要求 */
    private String content;

    /** 发布班级 id */
    private Long classId;

    /** 发布教师 id */
    private Long teacherId;

    /** 截止时间 */
    private LocalDateTime deadline;

    /** 满分 */
    private BigDecimal totalScore;

    /** 状态：0 草稿 1 已发布 2 已截止 */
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
