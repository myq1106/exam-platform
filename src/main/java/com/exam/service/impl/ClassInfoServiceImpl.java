package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.LoginUser;
import com.exam.dto.req.ClassCreateReq;
import com.exam.dto.req.ClassJoinReq;
import com.exam.dto.req.ClassUpdateReq;
import com.exam.entity.ClassInfo;
import com.exam.entity.ClassStudent;
import com.exam.entity.CourseClass;
import com.exam.entity.PaperClass;
import com.exam.entity.SysUser;
import com.exam.exception.BusinessException;
import com.exam.mapper.ClassInfoMapper;
import com.exam.mapper.ClassStudentMapper;
import com.exam.mapper.CourseClassMapper;
import com.exam.mapper.PaperClassMapper;
import com.exam.service.ClassInfoService;
import com.exam.service.SysUserService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.ClassStudentVO;
import com.exam.vo.ClassVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 班级信息 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class ClassInfoServiceImpl extends ServiceImpl<ClassInfoMapper, ClassInfo> implements ClassInfoService {

    /** 邀请码生成最大重试次数 */
    private static final int INVITE_CODE_MAX_RETRY = 5;

    private final ClassStudentMapper classStudentMapper;
    private final SysUserService sysUserService;
    private final PaperClassMapper paperClassMapper;
    private final CourseClassMapper courseClassMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassVO createClass(ClassCreateReq req) {
        Long teacherId = SecurityUtil.getCurrentUserId();
        ClassInfo classInfo = new ClassInfo();
        classInfo.setClassName(req.getClassName());
        classInfo.setDescription(req.getDescription());
        classInfo.setTeacherId(teacherId);
        classInfo.setStatus(1);
        classInfo.setInviteCode(generateInviteCode());
        save(classInfo);
        return toVO(classInfo);
    }

    @Override
    public Page<ClassVO> pageMyClasses(long pageNum, long pageSize) {
        LambdaQueryWrapper<ClassInfo> wrapper = new LambdaQueryWrapper<ClassInfo>()
                .orderByDesc(ClassInfo::getCreateTime);
        if (!isAdmin()) {
            wrapper.eq(ClassInfo::getTeacherId, SecurityUtil.getCurrentUserId());
        }
        Page<ClassInfo> page = page(new Page<>(pageNum, pageSize), wrapper);

        Page<ClassVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    @Override
    public List<ClassStudentVO> listStudents(Long classId) {
        return classStudentMapper.selectStudentsByClassId(classId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void joinClass(ClassJoinReq req) {
        Long studentId = SecurityUtil.getCurrentUserId();
        ClassInfo classInfo = getOne(new LambdaQueryWrapper<ClassInfo>()
                .eq(ClassInfo::getInviteCode, req.getInviteCode()), false);
        if (classInfo == null) {
            throw new BusinessException("邀请码无效或班级不存在");
        }

        boolean exists = classStudentMapper.exists(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, classInfo.getId())
                .eq(ClassStudent::getStudentId, studentId));
        if (exists) {
            return;
        }

        ClassStudent classStudent = new ClassStudent();
        classStudent.setClassId(classInfo.getId());
        classStudent.setStudentId(studentId);
        classStudentMapper.insert(classStudent);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassVO updateClass(ClassUpdateReq req) {
        ClassInfo classInfo = getById(req.getId());
        if (classInfo == null) {
            throw new BusinessException("班级不存在");
        }
        checkOwner(classInfo);
        if (cn.hutool.core.util.StrUtil.isNotBlank(req.getClassName())) {
            classInfo.setClassName(req.getClassName());
        }
        classInfo.setDescription(req.getDescription());
        if (req.getStatus() != null) {
            classInfo.setStatus(req.getStatus());
        }
        updateById(classInfo);
        return toVO(classInfo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addStudent(Long classId, String username) {
        ClassInfo classInfo = getById(classId);
        if (classInfo == null) {
            throw new BusinessException("班级不存在");
        }
        checkOwner(classInfo);
        SysUser student = sysUserService.getByUsername(username);
        if (student == null) {
            throw new BusinessException("学生账号不存在：" + username);
        }
        boolean exists = classStudentMapper.exists(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, classId)
                .eq(ClassStudent::getStudentId, student.getId()));
        if (exists) {
            throw new BusinessException("该学生已在班级中");
        }
        ClassStudent classStudent = new ClassStudent();
        classStudent.setClassId(classId);
        classStudent.setStudentId(student.getId());
        classStudentMapper.insert(classStudent);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeStudent(Long classId, Long studentId) {
        ClassInfo classInfo = getById(classId);
        if (classInfo == null) {
            throw new BusinessException("班级不存在");
        }
        checkOwner(classInfo);
        classStudentMapper.delete(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, classId)
                .eq(ClassStudent::getStudentId, studentId));
    }

    @Override
    public List<ClassVO> listMyClasses() {
        Long studentId = SecurityUtil.getCurrentUserId();
        List<ClassStudent> links = classStudentMapper.selectList(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getStudentId, studentId));
        if (links.isEmpty()) {
            return List.of();
        }
        List<Long> classIds = links.stream().map(ClassStudent::getClassId).distinct().toList();
        return list(new LambdaQueryWrapper<ClassInfo>()
                .in(ClassInfo::getId, classIds)
                .eq(ClassInfo::getStatus, 1)
                .orderByDesc(ClassInfo::getCreateTime))
                .stream().map(this::toVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void leaveClass(Long classId) {
        classStudentMapper.delete(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, classId)
                .eq(ClassStudent::getStudentId, SecurityUtil.getCurrentUserId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassVO resetInviteCode(Long classId) {
        ClassInfo classInfo = getById(classId);
        if (classInfo == null) {
            throw new BusinessException("班级不存在");
        }
        checkOwner(classInfo);
        classInfo.setInviteCode(generateInviteCode());
        updateById(classInfo);
        return toVO(classInfo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteClass(Long classId) {
        ClassInfo classInfo = getById(classId);
        if (classInfo == null) {
            throw new BusinessException("班级不存在");
        }
        checkOwner(classInfo);
        if (classStudentMapper.selectCount(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, classId)) > 0) {
            throw new BusinessException("班级还有学生，请先移除学生");
        }
        if (paperClassMapper.selectCount(new LambdaQueryWrapper<PaperClass>()
                .eq(PaperClass::getClassId, classId)) > 0) {
            throw new BusinessException("班级已关联试卷，请先调整试卷发布班级");
        }
        if (courseClassMapper.selectCount(new LambdaQueryWrapper<CourseClass>()
                .eq(CourseClass::getClassId, classId)) > 0) {
            throw new BusinessException("班级已关联课程，请先调整课程修读班级");
        }
        removeById(classId);
    }

    private void checkOwner(ClassInfo classInfo) {
        if (!isAdmin() && !SecurityUtil.getCurrentUserId().equals(classInfo.getTeacherId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能操作自己负责的班级");
        }
    }

    private boolean isAdmin() {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        return loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
    }

    /**
     * 生成全局唯一邀请码，最多重试 {@link #INVITE_CODE_MAX_RETRY} 次。
     */
    private String generateInviteCode() {
        for (int i = 0; i < INVITE_CODE_MAX_RETRY; i++) {
            String code = RandomUtil.randomString(6);
            long existingCount = count(new LambdaQueryWrapper<ClassInfo>().eq(ClassInfo::getInviteCode, code));
            if (existingCount == 0) {
                return code;
            }
        }
        throw new BusinessException("邀请码生成失败，请稍后重试");
    }

    /**
     * entity -> vo，避免直接返回 entity。
     */
    private ClassVO toVO(ClassInfo classInfo) {
        ClassVO vo = new ClassVO();
        BeanUtil.copyProperties(classInfo, vo);
        SysUser teacher = sysUserService.getById(classInfo.getTeacherId());
        if (teacher != null) {
            vo.setTeacherName(cn.hutool.core.util.StrUtil.blankToDefault(
                    teacher.getRealName(), teacher.getUsername()));
        }
        vo.setStudentCount(classStudentMapper.selectCount(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, classInfo.getId())));
        return vo;
    }
}
