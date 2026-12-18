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
 * 答疑回复实体，对应表 discussion_reply。
 *
 * @author exam
 */
@Data
@TableName("discussion_reply")
public class DiscussionReply implements Serializable {

    /** 回复 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 主题 id */
    private Long discussionId;

    /** 回复人 id */
    private Long userId;

    /** 父回复 id（楼中楼），直接回复主题时为空 */
    private Long parentId;

    /** 被回复用户 id */
    private Long replyToUserId;

    /** 回复内容 */
    private String content;

    /** 回复时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
