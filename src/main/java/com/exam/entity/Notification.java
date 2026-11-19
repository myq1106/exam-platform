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
 * 消息通知实体，对应表 notification。
 *
 * @author exam
 */
@Data
@TableName("notification")
public class Notification implements Serializable {

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 接收用户 id（sys_user.id） */
    private Long userId;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 类型：1 考试发布 2 成绩出炉 3 系统消息 */
    private Integer type;

    /** 关联业务 id（试卷 id / 答题记录 id） */
    private Long bizId;

    /** 是否已读：0 未读 1 已读 */
    private Integer isRead;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
