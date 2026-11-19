package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.req.CourseMaterialSaveReq;
import com.exam.entity.Course;
import com.exam.entity.CourseMaterial;
import com.exam.entity.SysUser;
import com.exam.exception.BusinessException;
import com.exam.mapper.CourseMapper;
import com.exam.mapper.CourseMaterialMapper;
import com.exam.mapper.SysUserMapper;
import com.exam.service.CourseMaterialService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.CourseMaterialVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 课程资料 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class CourseMaterialServiceImpl extends ServiceImpl<CourseMaterialMapper, CourseMaterial>
        implements CourseMaterialService {

    private final CourseMapper courseMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    public List<CourseMaterialVO> listByCourse(Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        checkReadable(course);

        List<CourseMaterial> materials = list(new LambdaQueryWrapper<CourseMaterial>()
                .eq(CourseMaterial::getCourseId, courseId)
                .orderByDesc(CourseMaterial::getCreateTime));
        if (materials.isEmpty()) {
            return List.of();
        }
        List<Long> uploaderIds = materials.stream().map(CourseMaterial::getUploaderId).distinct().toList();
        Map<Long, String> names = sysUserMapper.selectBatchIds(uploaderIds).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        u -> StrUtil.blankToDefault(u.getRealName(), u.getUsername()), (a, b) -> a));

        return materials.stream().map(m -> {
            CourseMaterialVO vo = new CourseMaterialVO();
            BeanUtil.copyProperties(m, vo);
            vo.setCourseName(course.getName());
            vo.setUploaderName(names.get(m.getUploaderId()));
            return vo;
        }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMaterial(CourseMaterialSaveReq req) {
        Course course = courseMapper.selectById(req.getCourseId());
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        if (!isAdmin() && !SecurityUtil.getCurrentUserId().equals(course.getTeacherId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能为自己负责的课程上传资料");
        }

        CourseMaterial material = new CourseMaterial();
        material.setCourseId(req.getCourseId());
        material.setTitle(StrUtil.trim(req.getTitle()));
        material.setDescription(StrUtil.trim(req.getDescription()));
        material.setFileName(StrUtil.trim(req.getFileName()));
        material.setFileUrl(StrUtil.trim(req.getFileUrl()));
        material.setUploaderId(SecurityUtil.getCurrentUserId());
        save(material);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMaterial(Long id) {
        CourseMaterial material = getById(id);
        if (material == null) {
            throw new BusinessException("资料不存在");
        }
        if (!isAdmin() && !SecurityUtil.getCurrentUserId().equals(material.getUploaderId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能删除自己上传的资料");
        }
        removeById(id);
    }

    private void checkReadable(Course course) {
        if (isStudent()) {
            if (!Integer.valueOf(1).equals(course.getStatus())) {
                throw new BusinessException(Result.CODE_FORBIDDEN, "课程未发布");
            }
            return;
        }
        if (!isAdmin() && !SecurityUtil.getCurrentUserId().equals(course.getTeacherId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "无权查看该课程资料");
        }
    }

    private boolean isAdmin() {
        return SecurityUtil.getLoginUser().getRoles().contains("ADMIN");
    }

    private boolean isStudent() {
        return SecurityUtil.getLoginUser().getRoles().contains("STUDENT");
    }
}
