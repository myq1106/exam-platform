package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 答疑主题视图对象。
 *
 * @author exam
 */
@Data
public class DiscussionVO implements Serializable {

    /** 主题 id */
    private Long id;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 发起人 id */
    private Long userId;

    /** 发起人账号 */
    private String username;

    /** 发起人姓名 */
    private String realName;

    /** 发起人角色 */
    private String roleName;

    /** 课程 id */
    private Long courseId;

    /** 课程名称 */
    private String courseName;

    /** 状态：0 讨论中 1 已解决 */
    private Integer status;

    /** 回复数 */
    private Integer replyCount;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 回复列表 */
    private List<DiscussionReplyVO> replies;
}
