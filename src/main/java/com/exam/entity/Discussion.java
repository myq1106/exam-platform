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
 * 答疑主题实体，对应表 discussion。
 *
 * @author exam
 */
@Data
@TableName("discussion")
public class Discussion implements Serializable {

    /** 主题 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 发起人 id */
    private Long userId;

    /** 关联课程 id */
    private Long courseId;

    /** 状态：0 讨论中 1 已解决 */
    private Integer status;

    /** 回复数 */
    private Integer replyCount;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
