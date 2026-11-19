package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.entity.Notification;
import com.exam.entity.Paper;

import java.math.BigDecimal;

/**
 * 消息通知 Service。
 *
 * @author exam
 */
public interface NotificationService extends IService<Notification> {

    /**
     * 试卷发布后通知班级内全部学生。
     */
    void notifyPaperPublished(Paper paper);

    /**
     * 阅卷完成后通知学生成绩。
     */
    void notifyGraded(Long studentId, Long recordId, String paperName, BigDecimal totalScore);

    /**
     * 给指定用户发送一条通知。
     */
    void notifyUser(Long userId, String title, String content, Integer type, Long bizId);

    /**
     * 系统公告：给指定角色的全部用户广播通知，roleKey 为空表示全体用户。
     */
    int broadcast(String title, String content, String roleKey);

    /**
     * 当前用户通知分页。
     */
    Page<Notification> pageMy(long pageNum, long pageSize);

    /**
     * 当前用户未读数量。
     */
    long unreadCount();

    /**
     * 标记单条已读。
     */
    void markRead(Long id);

    /**
     * 全部标记已读。
     */
    void markAllRead();
}
