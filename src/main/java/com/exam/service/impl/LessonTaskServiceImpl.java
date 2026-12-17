package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.LoginUser;
import com.exam.dto.req.LessonTaskSaveReq;
import com.exam.entity.Course;
import com.exam.entity.CourseLesson;
import com.exam.entity.LearningProgress;
import com.exam.entity.LessonTask;
import com.exam.exception.BusinessException;
import com.exam.mapper.CourseLessonMapper;
import com.exam.mapper.CourseMapper;
import com.exam.mapper.LearningProgressMapper;
import com.exam.mapper.LessonTaskMapper;
import com.exam.service.LessonTaskService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.LessonTaskVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 课时学习任务 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class LessonTaskServiceImpl extends ServiceImpl<LessonTaskMapper, LessonTask> implements LessonTaskService {

    private final LessonTaskMapper lessonTaskMapper;
    private final CourseLessonMapper courseLessonMapper;
    private final CourseMapper courseMapper;
    private final LearningProgressMapper learningProgressMapper;

    @Override
    public List<LessonTaskVO> listByCourse(Long courseId) {
        List<LessonTask> tasks = lessonTaskMapper.selectList(new LambdaQueryWrapper<LessonTask>()
                .eq(LessonTask::getCourseId, courseId)
                .orderByAsc(LessonTask::getSortOrder)
                .orderByAsc(LessonTask::getId));
        if (tasks.isEmpty()) {
            return List.of();
        }
        List<CourseLesson> lessons = courseLessonMapper.selectBatchIds(
                tasks.stream().map(LessonTask::getLessonId).distinct().toList());
        Map<Long, String> lessonTitles = lessons.stream()
                .collect(Collectors.toMap(CourseLesson::getId, CourseLesson::getTitle, (a, b) -> a));

        Map<Long, LearningProgress> progressMap = Map.of();
        if (isStudent()) {
            // 学生仅能看到已发布课时的任务，避免课时下架后任务仍然展示
            Set<Long> publishedLessonIds = lessons.stream()
                    .filter(lesson -> Integer.valueOf(1).equals(lesson.getStatus()))
                    .map(CourseLesson::getId)
                    .collect(Collectors.toSet());
            tasks = tasks.stream().filter(task -> publishedLessonIds.contains(task.getLessonId())).toList();
            if (!publishedLessonIds.isEmpty()) {
                progressMap = learningProgressMapper.selectList(new LambdaQueryWrapper<LearningProgress>()
                                .eq(LearningProgress::getUserId, SecurityUtil.getCurrentUserId())
                                .in(LearningProgress::getLessonId, publishedLessonIds))
                        .stream().collect(Collectors.toMap(LearningProgress::getLessonId, p -> p));
            }
        }

        List<LessonTaskVO> result = new ArrayList<>(tasks.size());
        for (LessonTask task : tasks) {
            LessonTaskVO vo = toVO(task);
            vo.setLessonTitle(lessonTitles.get(task.getLessonId()));
            LearningProgress progress = progressMap.get(task.getLessonId());
            if (progress != null) {
                vo.setProgress(progress.getProgress());
                vo.setCompleted(Integer.valueOf(2).equals(progress.getStatus()));
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LessonTaskVO save(LessonTaskSaveReq req) {
        Course course = courseMapper.selectById(req.getCourseId());
        checkOwner(course);
        CourseLesson lesson = courseLessonMapper.selectById(req.getLessonId());
        if (lesson == null || !req.getCourseId().equals(lesson.getCourseId())) {
            throw new BusinessException("课时不存在或不属于该课程");
        }

        LessonTask task;
        if (req.getId() != null) {
            task = lessonTaskMapper.selectById(req.getId());
            if (task == null) {
                throw new BusinessException("学习任务不存在");
            }
        } else {
            // 同一课时只保留一条任务，重复设置时更新
            task = lessonTaskMapper.selectOne(new LambdaQueryWrapper<LessonTask>()
                    .eq(LessonTask::getLessonId, req.getLessonId())
                    .last("LIMIT 1"));
            if (task == null) {
                task = new LessonTask();
            }
        }
        task.setCourseId(req.getCourseId());
        task.setLessonId(req.getLessonId());
        task.setRequired(req.getRequired() == null ? 1 : req.getRequired());
        task.setSuggestMinutes(req.getSuggestMinutes() == null ? 0 : Math.max(0, req.getSuggestMinutes()));
        task.setDeadline(req.getDeadline());
        task.setSortOrder(req.getSortOrder() == null ? 0 : req.getSortOrder());
        if (task.getId() == null) {
            lessonTaskMapper.insert(task);
        } else {
            lessonTaskMapper.updateById(task);
        }
        LessonTaskVO vo = toVO(task);
        vo.setLessonTitle(lesson.getTitle());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        LessonTask task = lessonTaskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("学习任务不存在");
        }
        checkOwner(courseMapper.selectById(task.getCourseId()));
        lessonTaskMapper.deleteById(id);
    }

    private LessonTaskVO toVO(LessonTask task) {
        LessonTaskVO vo = new LessonTaskVO();
        vo.setId(task.getId());
        vo.setCourseId(task.getCourseId());
        vo.setLessonId(task.getLessonId());
        vo.setRequired(task.getRequired());
        vo.setSuggestMinutes(task.getSuggestMinutes());
        vo.setDeadline(task.getDeadline());
        vo.setSortOrder(task.getSortOrder());
        return vo;
    }

    private void checkOwner(Course course) {
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        LoginUser user = SecurityUtil.getLoginUser();
        boolean isAdmin = user.getRoles() != null && user.getRoles().contains("ADMIN");
        if (!isAdmin && !SecurityUtil.getCurrentUserId().equals(course.getTeacherId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能设置自己课程的学习任务");
        }
    }

    private boolean isStudent() {
        LoginUser user = SecurityUtil.getLoginUser();
        return user.getRoles() != null && user.getRoles().contains("STUDENT")
                && !user.getRoles().contains("ADMIN") && !user.getRoles().contains("TEACHER");
    }
}
