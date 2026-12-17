package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.LoginUser;
import com.exam.dto.req.CourseLessonSaveReq;
import com.exam.entity.Course;
import com.exam.entity.CourseLesson;
import com.exam.entity.LearningProgress;
import com.exam.entity.LessonTask;
import com.exam.exception.BusinessException;
import com.exam.mapper.CourseLessonMapper;
import com.exam.mapper.CourseMapper;
import com.exam.mapper.LearningProgressMapper;
import com.exam.mapper.LessonTaskMapper;
import com.exam.service.CourseLessonService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.CourseLessonVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 课程课时 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class CourseLessonServiceImpl extends ServiceImpl<CourseLessonMapper, CourseLesson> implements CourseLessonService {

    private final CourseLessonMapper courseLessonMapper;
    private final CourseMapper courseMapper;
    private final LearningProgressMapper learningProgressMapper;
    private final LessonTaskMapper lessonTaskMapper;

    @Override
    public List<CourseLessonVO> listByCourse(Long courseId) {
        LambdaQueryWrapper<CourseLesson> wrapper = new LambdaQueryWrapper<CourseLesson>()
                .eq(CourseLesson::getCourseId, courseId)
                .orderByAsc(CourseLesson::getSortOrder)
                .orderByAsc(CourseLesson::getId);
        if (isStudent()) {
            wrapper.eq(CourseLesson::getStatus, 1);
        }
        List<CourseLesson> lessons = courseLessonMapper.selectList(wrapper);
        Map<Long, LearningProgress> progressMap = isStudent()
                ? currentProgressMap(lessons)
                : Map.of();
        return lessons.stream().map(lesson -> toVO(lesson, progressMap.get(lesson.getId()))).toList();
    }

    @Override
    public CourseLessonVO getDetail(Long id) {
        CourseLesson lesson = courseLessonMapper.selectById(id);
        if (lesson == null) {
            throw new BusinessException("课时不存在");
        }
        if (isStudent() && !Integer.valueOf(1).equals(lesson.getStatus())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "课时未发布");
        }
        LearningProgress progress = isStudent() ? currentProgress(lesson) : null;
        return toVO(lesson, progress);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseLessonVO save(CourseLessonSaveReq req) {
        Course course = courseMapper.selectById(req.getCourseId());
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        checkOwner(course);
        CourseLesson lesson;
        if (req.getId() == null) {
            lesson = new CourseLesson();
        } else {
            lesson = courseLessonMapper.selectById(req.getId());
            if (lesson == null) {
                throw new BusinessException("课时不存在");
            }
            checkOwner(courseMapper.selectById(lesson.getCourseId()));
        }
        lesson.setCourseId(req.getCourseId());
        lesson.setKnowledgeId(req.getKnowledgeId());
        lesson.setTitle(req.getTitle());
        lesson.setType(req.getType() == null ? 1 : req.getType());
        lesson.setVideoUrl(req.getVideoUrl());
        lesson.setContent(req.getContent());
        lesson.setDuration(req.getDuration() == null ? 0 : req.getDuration());
        lesson.setSortOrder(req.getSortOrder() == null ? 0 : req.getSortOrder());
        lesson.setStatus(req.getStatus() == null ? 0 : req.getStatus());
        if (lesson.getId() == null) {
            courseLessonMapper.insert(lesson);
        } else {
            courseLessonMapper.updateById(lesson);
        }
        return toVO(lesson, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        CourseLesson lesson = courseLessonMapper.selectById(id);
        if (lesson == null) {
            throw new BusinessException("课时不存在");
        }
        Course course = courseMapper.selectById(lesson.getCourseId());
        checkOwner(course);
        courseLessonMapper.deleteById(id);
        learningProgressMapper.delete(new LambdaQueryWrapper<LearningProgress>()
                .eq(LearningProgress::getLessonId, id));
        // 同步清理该课时的学习任务，避免残留无效任务
        lessonTaskMapper.delete(new LambdaQueryWrapper<LessonTask>()
                .eq(LessonTask::getLessonId, id));
    }

    private Map<Long, LearningProgress> currentProgressMap(List<CourseLesson> lessons) {
        if (lessons.isEmpty()) {
            return Map.of();
        }
        List<Long> lessonIds = lessons.stream().map(CourseLesson::getId).toList();
        return learningProgressMapper.selectList(new LambdaQueryWrapper<LearningProgress>()
                        .eq(LearningProgress::getUserId, SecurityUtil.getCurrentUserId())
                        .in(LearningProgress::getLessonId, lessonIds))
                .stream().collect(Collectors.toMap(LearningProgress::getLessonId, p -> p));
    }

    private LearningProgress currentProgress(CourseLesson lesson) {
        return learningProgressMapper.selectOne(new LambdaQueryWrapper<LearningProgress>()
                .eq(LearningProgress::getUserId, SecurityUtil.getCurrentUserId())
                .eq(LearningProgress::getLessonId, lesson.getId()));
    }

    private CourseLessonVO toVO(CourseLesson lesson, LearningProgress progress) {
        CourseLessonVO vo = new CourseLessonVO();
        BeanUtil.copyProperties(lesson, vo);
        if (progress != null) {
            vo.setProgress(progress.getProgress());
            vo.setPositionSeconds(progress.getPositionSeconds());
            vo.setCompleted(Integer.valueOf(2).equals(progress.getStatus()));
            vo.setLastStudyTime(progress.getLastStudyTime());
        }
        return vo;
    }

    private void checkOwner(Course course) {
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        if (!isAdmin() && !SecurityUtil.getCurrentUserId().equals(course.getTeacherId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能操作自己创建的课程的课时");
        }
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
