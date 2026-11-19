package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.LoginUser;
import com.exam.dto.req.HomeworkGradeReq;
import com.exam.dto.req.HomeworkSaveReq;
import com.exam.dto.req.HomeworkSubmitReq;
import com.exam.entity.ClassInfo;
import com.exam.entity.ClassStudent;
import com.exam.entity.Homework;
import com.exam.entity.HomeworkSubmission;
import com.exam.entity.SysUser;
import com.exam.exception.BusinessException;
import com.exam.mapper.ClassStudentMapper;
import com.exam.mapper.HomeworkMapper;
import com.exam.mapper.HomeworkSubmissionMapper;
import com.exam.service.ClassInfoService;
import com.exam.service.HomeworkService;
import com.exam.service.NotificationService;
import com.exam.service.SysUserService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.HomeworkSubmissionVO;
import com.exam.vo.HomeworkVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 作业 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class HomeworkServiceImpl extends ServiceImpl<HomeworkMapper, Homework> implements HomeworkService {

    private final HomeworkSubmissionMapper homeworkSubmissionMapper;
    private final ClassStudentMapper classStudentMapper;
    private final ClassInfoService classInfoService;
    private final SysUserService sysUserService;
    private final NotificationService notificationService;

    @Override
    public Page<HomeworkVO> pageHomeworks(String keyword, Integer status, long pageNum, long pageSize) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean admin = hasRole(loginUser, "ADMIN");
        boolean student = isOnlyStudent(loginUser);

        LambdaQueryWrapper<Homework> wrapper = new LambdaQueryWrapper<Homework>()
                .like(StrUtil.isNotBlank(keyword), Homework::getTitle, keyword)
                .orderByDesc(Homework::getCreateTime);

        List<Long> classIds = Collections.emptyList();
        if (student) {
            classIds = classStudentMapper.selectList(new LambdaQueryWrapper<ClassStudent>()
                            .eq(ClassStudent::getStudentId, loginUser.getUserId()))
                    .stream().map(ClassStudent::getClassId).distinct().toList();
            if (classIds.isEmpty()) {
                return new Page<>(pageNum, pageSize, 0);
            }
            wrapper.in(Homework::getClassId, classIds).in(Homework::getStatus, 1, 2);
            wrapper.eq(status != null, Homework::getStatus, status);
        } else {
            if (!admin) {
                wrapper.eq(Homework::getTeacherId, loginUser.getUserId());
            }
            wrapper.eq(status != null, Homework::getStatus, status);
        }

        Page<Homework> page = page(new Page<>(pageNum, pageSize), wrapper);
        Map<Long, HomeworkSubmission> mySubmissions = Collections.emptyMap();
        if (student && !page.getRecords().isEmpty()) {
            List<Long> homeworkIds = page.getRecords().stream().map(Homework::getId).toList();
            mySubmissions = homeworkSubmissionMapper.selectList(new LambdaQueryWrapper<HomeworkSubmission>()
                            .in(HomeworkSubmission::getHomeworkId, homeworkIds)
                            .eq(HomeworkSubmission::getStudentId, loginUser.getUserId()))
                    .stream().collect(Collectors.toMap(HomeworkSubmission::getHomeworkId, Function.identity(),
                            (a, b) -> a));
        }

        Page<HomeworkVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        Map<Long, HomeworkSubmission> myMap = mySubmissions;
        voPage.setRecords(page.getRecords().stream()
                .map(homework -> toVO(homework, !student, myMap.get(homework.getId())))
                .toList());
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HomeworkVO saveHomework(HomeworkSaveReq req) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean admin = hasRole(loginUser, "ADMIN");

        ClassInfo classInfo = classInfoService.getById(req.getClassId());
        if (classInfo == null) {
            throw new BusinessException("班级不存在");
        }
        if (!admin && !loginUser.getUserId().equals(classInfo.getTeacherId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能给自己负责的班级布置作业");
        }

        Homework homework;
        if (req.getId() == null) {
            homework = new Homework();
            homework.setTeacherId(loginUser.getUserId());
            homework.setStatus(req.getStatus() == null ? 0 : req.getStatus());
        } else {
            homework = getById(req.getId());
            if (homework == null) {
                throw new BusinessException("作业不存在");
            }
            checkOwner(homework);
            if (req.getStatus() != null) {
                homework.setStatus(req.getStatus());
            }
        }
        homework.setTitle(req.getTitle());
        homework.setContent(req.getContent());
        homework.setClassId(req.getClassId());
        homework.setDeadline(req.getDeadline());
        homework.setTotalScore(req.getTotalScore() == null ? new BigDecimal("100") : req.getTotalScore());
        boolean publishNow = req.getId() == null && Integer.valueOf(1).equals(homework.getStatus());
        saveOrUpdate(homework);
        if (publishNow) {
            notifyClass(homework);
        }
        return toVO(homework, true, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishHomework(Long id) {
        Homework homework = getById(id);
        if (homework == null) {
            throw new BusinessException("作业不存在");
        }
        checkOwner(homework);
        homework.setStatus(1);
        updateById(homework);
        notifyClass(homework);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteHomework(Long id) {
        Homework homework = getById(id);
        if (homework == null) {
            throw new BusinessException("作业不存在");
        }
        checkOwner(homework);
        homeworkSubmissionMapper.delete(new LambdaQueryWrapper<HomeworkSubmission>()
                .eq(HomeworkSubmission::getHomeworkId, id));
        removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitHomework(Long id, HomeworkSubmitReq req) {
        Homework homework = getById(id);
        if (homework == null) {
            throw new BusinessException("作业不存在");
        }
        if (!Integer.valueOf(1).equals(homework.getStatus())) {
            throw new BusinessException("作业未发布或已截止");
        }
        if (homework.getDeadline() != null && homework.getDeadline().isBefore(LocalDateTime.now())) {
            throw new BusinessException("已超过作业截止时间");
        }
        Long studentId = SecurityUtil.getCurrentUserId();
        boolean inClass = classStudentMapper.exists(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, homework.getClassId())
                .eq(ClassStudent::getStudentId, studentId));
        if (!inClass) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "你不是该班级学生");
        }

        HomeworkSubmission submission = homeworkSubmissionMapper.selectOne(
                new LambdaQueryWrapper<HomeworkSubmission>()
                        .eq(HomeworkSubmission::getHomeworkId, id)
                        .eq(HomeworkSubmission::getStudentId, studentId)
                        .last("LIMIT 1"));
        if (submission == null) {
            submission = new HomeworkSubmission();
            submission.setHomeworkId(id);
            submission.setStudentId(studentId);
            submission.setStatus(0);
        } else if (Integer.valueOf(1).equals(submission.getStatus())) {
            throw new BusinessException("作业已批改，不能重复提交");
        }
        submission.setContent(req.getContent());
        submission.setAttachmentUrl(req.getAttachmentUrl());
        submission.setSubmitTime(LocalDateTime.now());
        if (submission.getId() == null) {
            homeworkSubmissionMapper.insert(submission);
        } else {
            homeworkSubmissionMapper.updateById(submission);
        }
    }

    @Override
    public List<HomeworkSubmissionVO> listSubmissions(Long id) {
        Homework homework = getById(id);
        if (homework == null) {
            throw new BusinessException("作业不存在");
        }
        checkOwner(homework);
        return homeworkSubmissionMapper.selectVOsByHomeworkId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void gradeSubmission(Long id, Long submissionId, HomeworkGradeReq req) {
        Homework homework = getById(id);
        if (homework == null) {
            throw new BusinessException("作业不存在");
        }
        checkOwner(homework);
        HomeworkSubmission submission = homeworkSubmissionMapper.selectById(submissionId);
        if (submission == null || !id.equals(submission.getHomeworkId())) {
            throw new BusinessException("提交记录不存在");
        }
        if (homework.getTotalScore() != null && req.getScore().compareTo(homework.getTotalScore()) > 0) {
            throw new BusinessException("得分不能超过作业满分");
        }
        submission.setScore(req.getScore());
        submission.setComment(req.getComment());
        submission.setStatus(1);
        submission.setGradeTime(LocalDateTime.now());
        homeworkSubmissionMapper.updateById(submission);

        notificationService.notifyUser(submission.getStudentId(), "作业已批改",
                "你的作业《" + homework.getTitle() + "》已批改，得分 "
                        + req.getScore().stripTrailingZeros().toPlainString() + " 分。", 3, homework.getId());
    }

    private void notifyClass(Homework homework) {
        List<ClassStudent> students = classStudentMapper.selectList(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, homework.getClassId()));
        for (ClassStudent student : students) {
            notificationService.notifyUser(student.getStudentId(), "新的作业已发布",
                    "作业《" + homework.getTitle() + "》已发布，请及时完成。", 3, homework.getId());
        }
    }

    private void checkOwner(Homework homework) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        if (!hasRole(loginUser, "ADMIN") && !loginUser.getUserId().equals(homework.getTeacherId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能操作自己发布的作业");
        }
    }

    private HomeworkVO toVO(Homework homework, boolean withStats, HomeworkSubmission mySubmission) {
        HomeworkVO vo = new HomeworkVO();
        BeanUtil.copyProperties(homework, vo);
        ClassInfo classInfo = classInfoService.getById(homework.getClassId());
        if (classInfo != null) {
            vo.setClassName(classInfo.getClassName());
        }
        SysUser teacher = sysUserService.getById(homework.getTeacherId());
        if (teacher != null) {
            vo.setTeacherName(StrUtil.blankToDefault(teacher.getRealName(), teacher.getUsername()));
        }
        if (withStats) {
            vo.setSubmissionCount(homeworkSubmissionMapper.selectCount(new LambdaQueryWrapper<HomeworkSubmission>()
                    .eq(HomeworkSubmission::getHomeworkId, homework.getId())));
            vo.setStudentCount(classStudentMapper.selectCount(new LambdaQueryWrapper<ClassStudent>()
                    .eq(ClassStudent::getClassId, homework.getClassId())));
        }
        if (mySubmission != null) {
            HomeworkSubmissionVO submissionVO = new HomeworkSubmissionVO();
            BeanUtil.copyProperties(mySubmission, submissionVO);
            vo.setMySubmission(submissionVO);
        }
        return vo;
    }

    private boolean hasRole(LoginUser loginUser, String role) {
        return loginUser.getRoles() != null && loginUser.getRoles().contains(role);
    }

    private boolean isOnlyStudent(LoginUser loginUser) {
        return hasRole(loginUser, "STUDENT") && !hasRole(loginUser, "ADMIN") && !hasRole(loginUser, "TEACHER");
    }
}
