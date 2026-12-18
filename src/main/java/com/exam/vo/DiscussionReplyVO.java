package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 答疑回复视图对象。
 *
 * @author exam
 */
@Data
public class DiscussionReplyVO implements Serializable {

    /** 回复 id */
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 账号 */
    private String username;

    /** 姓名 */
    private String realName;

    /** 角色 */
    private String roleName;

    /** 父回复 id（楼中楼），直接回复主题时为空 */
    private Long parentId;

    /** 被回复用户 id */
    private Long replyToUserId;

    /** 被回复用户姓名 */
    private String replyToName;

    /** 内容 */
    private String content;

    /** 时间 */
    private LocalDateTime createTime;
}
