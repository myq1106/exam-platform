package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.LoginUser;
import com.exam.dto.req.CourseSaveReq;
import com.exam.entity.ClassInfo;
import com.exam.entity.ClassStudent;
import com.exam.entity.Course;
import com.exam.entity.CourseClass;
import com.exam.entity.CourseLesson;
import com.exam.entity.CourseMaterial;
import com.exam.entity.KnowledgePoint;
import com.exam.entity.LearningProgress;
import com.exam.entity.LessonTask;
import com.exam.entity.Question;
import com.exam.entity.SysUser;
import com.exam.exception.BusinessException;
import com.exam.mapper.ClassInfoMapper;
import com.exam.mapper.ClassStudentMapper;
import com.exam.mapper.CourseClassMapper;
import com.exam.mapper.CourseLessonMapper;
import com.exam.mapper.CourseMapper;
import com.exam.mapper.CourseMaterialMapper;
import com.exam.mapper.LearningProgressMapper;
import com.exam.mapper.LessonTaskMapper;
import com.exam.service.CourseService;
import com.exam.service.KnowledgePointService;
import com.exam.service.QuestionService;
import com.exam.service.SysUserService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.CourseVO;
import com.exam.vo.KnowledgePointVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 课程 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class CourseServiceImpl extends ServiceImpl<CourseMapper, Course> implements CourseService {

    private final KnowledgePointService knowledgePointService;
    private final QuestionService questionService;
    private final SysUserService sysUserService;
    private final CourseClassMapper courseClassMapper;
    private final ClassInfoMapper classInfoMapper;
    private final ClassStudentMapper classStudentMapper;
    private final CourseLessonMapper courseLessonMapper;
    private final CourseMaterialMapper courseMaterialMapper;
    private final LessonTaskMapper lessonTaskMapper;
    private final LearningProgressMapper learningProgressMapper;

    @Override
    public Page<CourseVO> pageCourses(String keyword, long pageNum, long pageSize) {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>()
                .like(StrUtil.isNotBlank(keyword), Course::getName, keyword)
                .orderByDesc(Course::getCreateTime);
        if (isStudent()) {
            wrapper.eq(Course::getStatus, 1);
            applyStudentClassScope(wrapper);
        } else if (!isAdmin()) {
            wrapper.eq(Course::getTeacherId, SecurityUtil.getCurrentUserId());
        }
        Page<Course> page = page(new Page<>(pageNum, pageSize), wrapper);
        Page<CourseVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream().map(course -> toVO(course, false)).toList());
        return voPage;
    }

    @Override
    public List<CourseVO> listOptions() {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>().orderByAsc(Course::getId);
        if (isStudent()) {
            wrapper.eq(Course::getStatus, 1);
            applyStudentClassScope(wrapper);
        } else if (!isAdmin()) {
            wrapper.eq(Course::getTeacherId, SecurityUtil.getCurrentUserId());
        }
        return list(wrapper).stream().map(course -> toVO(course, false)).toList();
    }

    @Override
    public CourseVO getCourseDetail(Long id) {
        Course course = getById(id);
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        if (isStudent()) {
            if (!Integer.valueOf(1).equals(course.getStatus())) {
                throw new BusinessException(Result.CODE_FORBIDDEN, "课程未发布");
            }
            List<Long> courseClassIds = listCourseClassIds(id);
            if (!courseClassIds.isEmpty()) {
                List<Long> myClassIds = currentStudentClassIds();
                if (myClassIds.stream().noneMatch(courseClassIds::contains)) {
                    throw new BusinessException(Result.CODE_FORBIDDEN, "该课程未分配给你所在的班级");
                }
            }
        }
        return toVO(course, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseVO saveCourse(CourseSaveReq req) {
        if (StrUtil.isBlank(req.getName())) {
            throw new BusinessException("课程名称不能为空");
        }
        Course course;
        if (req.getId() == null) {
            course = new Course();
            course.setTeacherId(SecurityUtil.getCurrentUserId());
            course.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        } else {
            course = getById(req.getId());
            if (course == null) {
                throw new BusinessException("课程不存在");
            }
            checkOwner(course);
            if (req.getStatus() != null) {
                course.setStatus(req.getStatus());
            }
        }
        course.setName(req.getName());
        course.setDescription(req.getDescription());
        course.setCover(req.getCover());
        saveOrUpdate(course);
        if (req.getClassIds() != null) {
            saveCourseClasses(course.getId(), req.getClassIds());
        }
        return toVO(course, false);
    }

    /**
     * 重建课程与班级的关联关系；班级必须存在且属于当前教师（管理员不受限）。
     */
    private void saveCourseClasses(Long courseId, List<Long> classIds) {
        Set<Long> distinctIds = new LinkedHashSet<>(classIds);
        distinctIds.remove(null);
        if (!distinctIds.isEmpty()) {
            List<ClassInfo> classes = classInfoMapper.selectBatchIds(distinctIds);
            if (classes.size() != distinctIds.size()) {
                throw new BusinessException("存在无效的班级，请刷新后重试");
            }
            if (!isAdmin()) {
                Long teacherId = SecurityUtil.getCurrentUserId();
                boolean foreign = classes.stream().anyMatch(c -> !teacherId.equals(c.getTeacherId()));
                if (foreign) {
                    throw new BusinessException(Result.CODE_FORBIDDEN, "只能将课程分配给自己的班级");
                }
            }
        }
        courseClassMapper.delete(new LambdaQueryWrapper<CourseClass>()
                .eq(CourseClass::getCourseId, courseId));
        List<CourseClass> links = new ArrayList<>();
        for (Long classId : distinctIds) {
            CourseClass link = new CourseClass();
            link.setCourseId(courseId);
            link.setClassId(classId);
            links.add(link);
        }
        for (CourseClass link : links) {
            courseClassMapper.insert(link);
        }
    }

    /**
     * 学生可见范围：已分配给所在班级的课程 + 未分配班级的全校公开课。
     */
    private void applyStudentClassScope(LambdaQueryWrapper<Course> wrapper) {
        List<Long> classIds = currentStudentClassIds();
        if (classIds.isEmpty()) {
            wrapper.notInSql(Course::getId, "SELECT course_id FROM course_class");
            return;
        }
        String idList = classIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        wrapper.and(w -> w
                .inSql(Course::getId, "SELECT course_id FROM course_class WHERE class_id IN (" + idList + ")")
                .or()
                .notInSql(Course::getId, "SELECT course_id FROM course_class"));
    }

    private List<Long> currentStudentClassIds() {
        return classStudentMapper.selectList(new LambdaQueryWrapper<ClassStudent>()
                        .eq(ClassStudent::getStudentId, SecurityUtil.getCurrentUserId()))
                .stream().map(ClassStudent::getClassId).distinct().toList();
    }

    private List<Long> listCourseClassIds(Long courseId) {
        return courseClassMapper.selectList(new LambdaQueryWrapper<CourseClass>()
                        .eq(CourseClass::getCourseId, courseId))
                .stream().map(CourseClass::getClassId).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCourse(Long id) {
        Course course = getById(id);
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        checkOwner(course);
        long chapterCount = knowledgePointService.count(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getCourseId, id));
        if (chapterCount > 0) {
            throw new BusinessException("课程下还有 " + chapterCount + " 个章节，请先删除章节");
        }
        courseClassMapper.delete(new LambdaQueryWrapper<CourseClass>()
                .eq(CourseClass::getCourseId, id));
        // 级联清理课时、学习任务、课程资料与学习进度，避免产生孤儿数据
        courseLessonMapper.delete(new LambdaQueryWrapper<CourseLesson>()
                .eq(CourseLesson::getCourseId, id));
        lessonTaskMapper.delete(new LambdaQueryWrapper<LessonTask>()
                .eq(LessonTask::getCourseId, id));
        courseMaterialMapper.delete(new LambdaQueryWrapper<CourseMaterial>()
                .eq(CourseMaterial::getCourseId, id));
        learningProgressMapper.delete(new LambdaQueryWrapper<LearningProgress>()
                .eq(LearningProgress::getCourseId, id));
        removeById(id);
    }

    private void checkOwner(Course course) {
        if (!isAdmin() && !SecurityUtil.getCurrentUserId().equals(course.getTeacherId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能操作自己创建的课程");
        }
    }

    private CourseVO toVO(Course course, boolean withChapters) {
        CourseVO vo = new CourseVO();
        BeanUtil.copyProperties(course, vo);
        SysUser teacher = sysUserService.getById(course.getTeacherId());
        if (teacher != null) {
            vo.setTeacherName(StrUtil.blankToDefault(teacher.getRealName(), teacher.getUsername()));
        }
        List<KnowledgePoint> points = knowledgePointService.list(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getCourseId, course.getId())
                .orderByAsc(KnowledgePoint::getSortOrder)
                .orderByAsc(KnowledgePoint::getId));
        vo.setChapterCount((long) points.size());
        if (withChapters) {
            vo.setChapters(points.stream().map(this::toChapterVO).toList());
        }
        List<Long> classIds = listCourseClassIds(course.getId());
        vo.setClassIds(classIds);
        if (!classIds.isEmpty()) {
            vo.setClassNames(classInfoMapper.selectBatchIds(classIds).stream()
                    .map(ClassInfo::getClassName).toList());
        } else {
            vo.setClassNames(List.of());
        }
        return vo;
    }

    private KnowledgePointVO toChapterVO(KnowledgePoint point) {
        KnowledgePointVO vo = new KnowledgePointVO();
        BeanUtil.copyProperties(point, vo);
        vo.setQuestionCount(questionService.count(new LambdaQueryWrapper<Question>()
                .eq(Question::getKnowledgeId, point.getId())));
        return vo;
    }

    private boolean isAdmin() {
        LoginUser user = SecurityUtil.getLoginUser();
        return user.getRoles() != null && user.getRoles().contains("ADMIN");
    }

    private boolean isStudent() {
        LoginUser user = SecurityUtil.getLoginUser();
        return user.getRoles() != null && user.getRoles().contains("STUDENT")
                && !user.getRoles().contains("ADMIN") && !user.getRoles().contains("TEACHER");
    }
}
