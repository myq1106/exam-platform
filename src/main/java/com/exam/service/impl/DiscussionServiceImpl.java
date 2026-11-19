package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.LoginUser;
import com.exam.dto.req.DiscussionCreateReq;
import com.exam.dto.req.DiscussionReplyReq;
import com.exam.entity.Course;
import com.exam.entity.Discussion;
import com.exam.entity.DiscussionReply;
import com.exam.entity.SysUser;
import com.exam.exception.BusinessException;
import com.exam.mapper.DiscussionMapper;
import com.exam.mapper.DiscussionReplyMapper;
import com.exam.mapper.SysRoleMapper;
import com.exam.service.CourseService;
import com.exam.service.DiscussionService;
import com.exam.service.NotificationService;
import com.exam.service.SysUserService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.DiscussionReplyVO;
import com.exam.vo.DiscussionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 答疑讨论 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class DiscussionServiceImpl extends ServiceImpl<DiscussionMapper, Discussion>
        implements DiscussionService {

    private final DiscussionReplyMapper discussionReplyMapper;
    private final SysUserService sysUserService;
    private final SysRoleMapper sysRoleMapper;
    private final CourseService courseService;
    private final NotificationService notificationService;

    @Override
    public Page<DiscussionVO> pageDiscussions(String keyword, Integer status, Long courseId,
                                              long pageNum, long pageSize) {
        LambdaQueryWrapper<Discussion> wrapper = new LambdaQueryWrapper<Discussion>()
                .like(StrUtil.isNotBlank(keyword), Discussion::getTitle, keyword)
                .eq(status != null, Discussion::getStatus, status)
                .eq(courseId != null, Discussion::getCourseId, courseId)
                .orderByAsc(Discussion::getStatus)
                .orderByDesc(Discussion::getUpdateTime);
        Page<Discussion> page = page(new Page<>(pageNum, pageSize), wrapper);

        Map<Long, SysUser> users = loadUsers(page.getRecords().stream().map(Discussion::getUserId).toList());
        Map<Long, Course> courses = loadCourses(page.getRecords().stream()
                .map(Discussion::getCourseId).filter(java.util.Objects::nonNull).toList());

        Page<DiscussionVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream()
                .map(discussion -> toVO(discussion, users, courses, false))
                .toList());
        return voPage;
    }

    @Override
    public DiscussionVO getDiscussionDetail(Long id) {
        Discussion discussion = getById(id);
        if (discussion == null) {
            throw new BusinessException("答疑主题不存在");
        }
        Map<Long, SysUser> users = loadUsers(List.of(discussion.getUserId()));
        Map<Long, Course> courses = discussion.getCourseId() == null ? Collections.emptyMap()
                : loadCourses(List.of(discussion.getCourseId()));
        DiscussionVO vo = toVO(discussion, users, courses, true);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DiscussionVO createDiscussion(DiscussionCreateReq req) {
        if (req.getCourseId() != null && courseService.getById(req.getCourseId()) == null) {
            throw new BusinessException("课程不存在");
        }
        Discussion discussion = new Discussion();
        discussion.setTitle(req.getTitle());
        discussion.setContent(req.getContent());
        discussion.setCourseId(req.getCourseId());
        discussion.setUserId(SecurityUtil.getCurrentUserId());
        discussion.setStatus(0);
        discussion.setReplyCount(0);
        save(discussion);

        return getDiscussionDetail(discussion.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replyDiscussion(Long id, DiscussionReplyReq req) {
        Discussion discussion = getById(id);
        if (discussion == null) {
            throw new BusinessException("答疑主题不存在");
        }
        DiscussionReply reply = new DiscussionReply();
        reply.setDiscussionId(id);
        reply.setUserId(SecurityUtil.getCurrentUserId());
        reply.setContent(req.getContent());
        discussionReplyMapper.insert(reply);

        discussion.setReplyCount((discussion.getReplyCount() == null ? 0 : discussion.getReplyCount()) + 1);
        discussion.setUpdateTime(LocalDateTime.now());
        updateById(discussion);

        Long currentUserId = SecurityUtil.getCurrentUserId();
        if (!currentUserId.equals(discussion.getUserId())) {
            notificationService.notifyUser(discussion.getUserId(), "答疑有新回复",
                    "你发起的「" + discussion.getTitle() + "」有新的回复，点击查看。", 3, discussion.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolveDiscussion(Long id) {
        Discussion discussion = getById(id);
        if (discussion == null) {
            throw new BusinessException("答疑主题不存在");
        }
        checkManagePermission(discussion);
        discussion.setStatus(1);
        discussion.setUpdateTime(LocalDateTime.now());
        updateById(discussion);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDiscussion(Long id) {
        Discussion discussion = getById(id);
        if (discussion == null) {
            throw new BusinessException("答疑主题不存在");
        }
        checkManagePermission(discussion);
        discussionReplyMapper.delete(new LambdaQueryWrapper<DiscussionReply>()
                .eq(DiscussionReply::getDiscussionId, id));
        removeById(id);
    }

    private void checkManagePermission(Discussion discussion) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean manage = hasRole(loginUser, "ADMIN") || hasRole(loginUser, "TEACHER");
        if (!manage && !loginUser.getUserId().equals(discussion.getUserId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能操作自己发起的答疑");
        }
    }

    private DiscussionVO toVO(Discussion discussion, Map<Long, SysUser> users,
                              Map<Long, Course> courses, boolean withReplies) {
        DiscussionVO vo = new DiscussionVO();
        BeanUtil.copyProperties(discussion, vo);
        SysUser user = users.get(discussion.getUserId());
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setRealName(StrUtil.blankToDefault(user.getRealName(), user.getUsername()));
            vo.setRoleName(roleNameOf(user.getId()));
        }
        Course course = discussion.getCourseId() == null ? null : courses.get(discussion.getCourseId());
        if (course != null) {
            vo.setCourseName(course.getName());
        }
        if (withReplies) {
            List<DiscussionReply> replies = discussionReplyMapper.selectList(
                    new LambdaQueryWrapper<DiscussionReply>()
                            .eq(DiscussionReply::getDiscussionId, discussion.getId())
                            .orderByAsc(DiscussionReply::getCreateTime)
                            .orderByAsc(DiscussionReply::getId));
            Map<Long, SysUser> replyUsers = loadUsers(replies.stream().map(DiscussionReply::getUserId).toList());
            vo.setReplies(replies.stream().map(reply -> {
                DiscussionReplyVO replyVO = new DiscussionReplyVO();
                BeanUtil.copyProperties(reply, replyVO);
                SysUser replyUser = replyUsers.get(reply.getUserId());
                if (replyUser != null) {
                    replyVO.setUsername(replyUser.getUsername());
                    replyVO.setRealName(StrUtil.blankToDefault(replyUser.getRealName(), replyUser.getUsername()));
                    replyVO.setRoleName(roleNameOf(replyUser.getId()));
                }
                return replyVO;
            }).toList());
        }
        return vo;
    }

    private Map<Long, SysUser> loadUsers(List<Long> userIds) {
        List<Long> ids = userIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return sysUserService.listByIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, Course> loadCourses(List<Long> courseIds) {
        List<Long> ids = courseIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return courseService.listByIds(ids).stream()
                .collect(Collectors.toMap(Course::getId, Function.identity(), (a, b) -> a));
    }

    private String roleNameOf(Long userId) {
        List<String> keys = sysRoleMapper.selectRoleKeysByUserId(userId);
        if (keys == null || keys.isEmpty()) {
            return "用户";
        }
        String key = keys.get(0);
        return switch (key) {
            case "ADMIN" -> "管理员";
            case "TEACHER" -> "教师";
            case "STUDENT" -> "学生";
            default -> key;
        };
    }

    private boolean hasRole(LoginUser loginUser, String role) {
        return loginUser.getRoles() != null && loginUser.getRoles().contains(role);
    }
}
