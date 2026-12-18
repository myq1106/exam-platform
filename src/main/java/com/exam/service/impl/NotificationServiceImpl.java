package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.entity.ClassStudent;
import com.exam.entity.Notification;
import com.exam.entity.Paper;
import com.exam.entity.PaperClass;
import com.exam.entity.SysRole;
import com.exam.entity.SysUser;
import com.exam.entity.SysUserRole;
import com.exam.exception.BusinessException;
import com.exam.mapper.ClassStudentMapper;
import com.exam.mapper.NotificationMapper;
import com.exam.mapper.PaperClassMapper;
import com.exam.mapper.SysUserRoleMapper;
import com.exam.service.NotificationService;
import com.exam.service.NotificationStreamService;
import com.exam.service.SysRoleService;
import com.exam.service.SysUserService;
import com.exam.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 消息通知 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification>
        implements NotificationService {

    private final ClassStudentMapper classStudentMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysUserService sysUserService;
    private final SysRoleService sysRoleService;
    private final PaperClassMapper paperClassMapper;
    private final NotificationStreamService notificationStreamService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void notifyPaperPublished(Paper paper) {
        if (paper == null || Integer.valueOf(1).equals(paper.getSource())) {
            return;
        }
        Set<Long> classIds = new LinkedHashSet<>(paperClassMapper.selectList(
                        new LambdaQueryWrapper<PaperClass>().eq(PaperClass::getPaperId, paper.getId()))
                .stream().map(PaperClass::getClassId).toList());
        if (paper.getClassId() != null && paper.getClassId() > 0) {
            classIds.add(paper.getClassId());
        }
        if (classIds.isEmpty()) {
            return;
        }
        List<ClassStudent> students = classStudentMapper.selectList(
                new LambdaQueryWrapper<ClassStudent>().in(ClassStudent::getClassId, classIds));
        if (students.isEmpty()) {
            return;
        }
        Set<Long> studentIds = new LinkedHashSet<>();
        for (ClassStudent student : students) {
            studentIds.add(student.getStudentId());
        }
        List<Notification> notifications = new ArrayList<>();
        for (Long studentId : studentIds) {
            notifications.add(build(studentId, "新的考试已发布",
                    "试卷《" + paper.getPaperName() + "》已发布，请及时完成作答。", 1, paper.getId()));
        }
        saveBatch(notifications);
        // 落库后即时推送给在线学生（浏览器无需刷新即可看到）
        notifications.forEach(notificationStreamService::push);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void notifyGraded(Long studentId, Long recordId, String paperName, BigDecimal totalScore) {
        if (studentId == null) {
            return;
        }
        String score = totalScore == null ? "0" : totalScore.stripTrailingZeros().toPlainString();
        Notification notification = build(studentId, "成绩已出炉",
                "你的《" + Objects.toString(paperName, "试卷") + "》成绩已出炉，总分 " + score + " 分，点击查看详情。",
                2, recordId);
        save(notification);
        notificationStreamService.push(notification);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void notifyUser(Long userId, String title, String content, Integer type, Long bizId) {
        // 接收人必须为有效用户，避免因误传班级 id、0 等造成通知越权可见
        if (userId == null || userId <= 0) {
            return;
        }
        Notification notification = build(userId, title, content, type == null ? 3 : type, bizId);
        save(notification);
        notificationStreamService.push(notification);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int broadcast(String title, String content, String roleKey) {
        List<Long> userIds;
        if (roleKey == null || roleKey.isBlank()) {
            userIds = sysUserService.list().stream().map(SysUser::getId).toList();
        } else {
            userIds = sysUserRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                            .eq(SysUserRole::getRoleId, roleIdOf(roleKey)))
                    .stream().map(SysUserRole::getUserId).distinct().toList();
        }
        if (userIds.isEmpty()) {
            return 0;
        }
        List<Notification> notifications = userIds.stream()
                .map(userId -> build(userId, title, content, 3, null))
                .toList();
        saveBatch(notifications);
        notifications.forEach(notificationStreamService::push);
        return notifications.size();
    }

    private Long roleIdOf(String roleKey) {
        SysRole role = sysRoleService.getOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, roleKey), false);
        if (role == null) {
            throw new BusinessException("角色不存在：" + roleKey);
        }
        return role.getId();
    }

    @Override
    public Page<Notification> pageMy(long pageNum, long pageSize) {
        Long userId = SecurityUtil.getCurrentUserId();
        return page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .orderByAsc(Notification::getIsRead)
                .orderByDesc(Notification::getCreateTime));
    }

    @Override
    public long unreadCount() {
        Long userId = SecurityUtil.getCurrentUserId();
        return count(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long id) {
        Notification notification = getById(id);
        if (notification == null) {
            throw new BusinessException("通知不存在");
        }
        if (!SecurityUtil.getCurrentUserId().equals(notification.getUserId())) {
            throw new BusinessException("只能操作自己的通知");
        }
        notification.setIsRead(1);
        updateById(notification);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAllRead() {
        Long userId = SecurityUtil.getCurrentUserId();
        update(new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1));
    }

    private Notification build(Long userId, String title, String content, Integer type, Long bizId) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type);
        notification.setBizId(bizId);
        notification.setIsRead(0);
        return notification;
    }
}
