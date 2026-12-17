package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.dto.req.LearningProgressReq;
import com.exam.entity.CourseLesson;
import com.exam.entity.LearningProgress;
import com.exam.entity.StudyDurationLog;
import com.exam.exception.BusinessException;
import com.exam.mapper.CourseLessonMapper;
import com.exam.mapper.LearningProgressMapper;
import com.exam.mapper.StudyDurationLogMapper;
import com.exam.service.CourseService;
import com.exam.service.GrowthService;
import com.exam.service.LearningService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.CourseLearningDetailVO;
import com.exam.vo.CourseLearningVO;
import com.exam.vo.CourseLessonVO;
import com.exam.vo.CourseVO;
import com.exam.vo.DurationPointVO;
import com.exam.vo.StudyDurationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 课程学习 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class LearningServiceImpl implements LearningService {

    private final CourseLessonMapper courseLessonMapper;
    private final LearningProgressMapper learningProgressMapper;
    private final StudyDurationLogMapper studyDurationLogMapper;
    private final CourseService courseService;
    private final GrowthService growthService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reportProgress(LearningProgressReq req) {
        Long userId = SecurityUtil.getCurrentUserId();
        CourseLesson lesson = courseLessonMapper.selectById(req.getLessonId());
        if (lesson == null) {
            throw new BusinessException("课时不存在");
        }
        if (!Integer.valueOf(1).equals(lesson.getStatus())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "课时未发布");
        }
        int progress = Math.max(0, Math.min(100, req.getProgress() == null ? 0 : req.getProgress()));

        LearningProgress existing = learningProgressMapper.selectOne(new LambdaQueryWrapper<LearningProgress>()
                .eq(LearningProgress::getUserId, userId)
                .eq(LearningProgress::getLessonId, lesson.getId()));
        boolean wasCompleted = existing != null && Integer.valueOf(2).equals(existing.getStatus());
        int newProgress = existing == null ? progress : Math.max(existing.getProgress(), progress);
        int newStatus = newProgress >= 100 ? 2 : (newProgress > 0 ? 1 : 0);

        if (existing == null) {
            existing = new LearningProgress();
            existing.setUserId(userId);
            existing.setCourseId(lesson.getCourseId());
            existing.setLessonId(lesson.getId());
        }
        existing.setProgress(newProgress);
        existing.setStatus(newStatus);
        existing.setLastStudyTime(LocalDateTime.now());
        if (req.getPositionSeconds() != null) {
            // 记录播放位置，供下次进入课时断点续播；已完成课时保留续播位置 0
            existing.setPositionSeconds(newStatus == 2 ? 0 : Math.max(0, req.getPositionSeconds()));
        } else if (existing.getPositionSeconds() == null) {
            existing.setPositionSeconds(0);
        }
        if (existing.getId() == null) {
            learningProgressMapper.insert(existing);
        } else {
            learningProgressMapper.updateById(existing);
        }

        int watched = req.getWatchedSeconds() == null ? 0 : Math.min(req.getWatchedSeconds(), 3600);
        if (watched > 0) {
            StudyDurationLog log = new StudyDurationLog();
            log.setUserId(userId);
            log.setCourseId(lesson.getCourseId());
            log.setLessonId(lesson.getId());
            log.setDurationSeconds(watched);
            log.setStudyDate(LocalDate.now());
            studyDurationLogMapper.insert(log);
        }

        if (newStatus == 2 && !wasCompleted) {
            growthService.awardPoints(userId, 6, 10, "完成课时《" + lesson.getTitle() + "》", lesson.getId());
            growthService.evaluateAchievements(userId);
        }
    }

    @Override
    public List<CourseLearningVO> myCourses() {
        Long userId = SecurityUtil.getCurrentUserId();
        List<CourseVO> courses = courseService.listOptions();
        List<CourseLearningVO> result = new ArrayList<>();
        for (CourseVO course : courses) {
            Long lessonCount = courseLessonMapper.selectCount(new LambdaQueryWrapper<CourseLesson>()
                    .eq(CourseLesson::getCourseId, course.getId())
                    .eq(CourseLesson::getStatus, 1));
            Long completedCount = learningProgressMapper.selectCount(new LambdaQueryWrapper<LearningProgress>()
                    .eq(LearningProgress::getUserId, userId)
                    .eq(LearningProgress::getCourseId, course.getId())
                    .eq(LearningProgress::getStatus, 2));
            long totalSeconds = sumSeconds(userId, course.getId(), null);

            CourseLearningVO vo = new CourseLearningVO();
            vo.setCourseId(course.getId());
            vo.setCourseName(course.getName());
            vo.setDescription(course.getDescription());
            vo.setCover(course.getCover());
            vo.setTeacherName(course.getTeacherName());
            vo.setLessonCount(lessonCount);
            vo.setCompletedCount(completedCount);
            vo.setProgressPercent(lessonCount == 0 ? 0
                    : (int) Math.round(completedCount * 100.0 / lessonCount));
            vo.setTotalStudySeconds(totalSeconds);
            result.add(vo);
        }
        return result;
    }

    @Override
    public CourseLearningDetailVO courseDetail(Long courseId) {
        Long userId = SecurityUtil.getCurrentUserId();
        CourseVO course = courseService.getCourseDetail(courseId);
        List<CourseLesson> lessons = courseLessonMapper.selectList(new LambdaQueryWrapper<CourseLesson>()
                .eq(CourseLesson::getCourseId, courseId)
                .eq(CourseLesson::getStatus, 1)
                .orderByAsc(CourseLesson::getSortOrder)
                .orderByAsc(CourseLesson::getId));

        Map<Long, LearningProgress> progressMap = lessons.isEmpty() ? Map.of()
                : learningProgressMapper.selectList(
                        new LambdaQueryWrapper<LearningProgress>()
                                .eq(LearningProgress::getUserId, userId)
                                .in(LearningProgress::getLessonId, lessons.stream().map(CourseLesson::getId).toList()))
                .stream().collect(Collectors.toMap(LearningProgress::getLessonId, p -> p));

        List<CourseLessonVO> lessonVOs = new ArrayList<>();
        for (CourseLesson lesson : lessons) {
            LearningProgress progress = progressMap.get(lesson.getId());
            CourseLessonVO vo = new CourseLessonVO();
            vo.setId(lesson.getId());
            vo.setCourseId(lesson.getCourseId());
            vo.setKnowledgeId(lesson.getKnowledgeId());
            vo.setTitle(lesson.getTitle());
            vo.setType(lesson.getType());
            vo.setVideoUrl(lesson.getVideoUrl());
            vo.setContent(lesson.getContent());
            vo.setDuration(lesson.getDuration());
            vo.setSortOrder(lesson.getSortOrder());
            vo.setStatus(lesson.getStatus());
            if (progress != null) {
                vo.setProgress(progress.getProgress());
                vo.setCompleted(Integer.valueOf(2).equals(progress.getStatus()));
                vo.setLastStudyTime(progress.getLastStudyTime());
            }
            lessonVOs.add(vo);
        }

        long completed = lessonVOs.stream().filter(l -> Boolean.TRUE.equals(l.getCompleted())).count();
        CourseLearningDetailVO vo = new CourseLearningDetailVO();
        vo.setCourseId(course.getId());
        vo.setCourseName(course.getName());
        vo.setDescription(course.getDescription());
        vo.setCover(course.getCover());
        vo.setTeacherName(course.getTeacherName());
        vo.setLessonCount((long) lessonVOs.size());
        vo.setCompletedCount(completed);
        vo.setProgressPercent(lessonVOs.isEmpty() ? 0 : (int) Math.round(completed * 100.0 / lessonVOs.size()));
        vo.setLessons(lessonVOs);
        return vo;
    }

    @Override
    public StudyDurationVO duration(int days) {
        Long userId = SecurityUtil.getCurrentUserId();
        int n = Math.max(1, Math.min(days, 30));
        List<StudyDurationLog> logs = studyDurationLogMapper.selectList(new LambdaQueryWrapper<StudyDurationLog>()
                .eq(StudyDurationLog::getUserId, userId));
        long total = logs.stream().mapToLong(StudyDurationLog::getDurationSeconds).sum();
        LocalDate today = LocalDate.now();
        long todaySeconds = logs.stream()
                .filter(l -> today.equals(l.getStudyDate()))
                .mapToLong(StudyDurationLog::getDurationSeconds).sum();
        Map<LocalDate, Long> byDate = logs.stream().collect(Collectors.groupingBy(
                StudyDurationLog::getStudyDate, Collectors.summingLong(StudyDurationLog::getDurationSeconds)));

        List<DurationPointVO> trend = new ArrayList<>();
        for (int i = n - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            DurationPointVO point = new DurationPointVO();
            point.setDate(d.toString());
            point.setSeconds(byDate.getOrDefault(d, 0L));
            trend.add(point);
        }

        StudyDurationVO vo = new StudyDurationVO();
        vo.setTotalSeconds(total);
        vo.setTodaySeconds(todaySeconds);
        vo.setTrend(trend);
        return vo;
    }

    private long sumSeconds(Long userId, Long courseId, LocalDate date) {
        LambdaQueryWrapper<StudyDurationLog> wrapper = new LambdaQueryWrapper<StudyDurationLog>()
                .eq(StudyDurationLog::getUserId, userId);
        if (courseId != null) {
            wrapper.eq(StudyDurationLog::getCourseId, courseId);
        }
        if (date != null) {
            wrapper.eq(StudyDurationLog::getStudyDate, date);
        }
        return studyDurationLogMapper.selectList(wrapper).stream()
                .mapToLong(StudyDurationLog::getDurationSeconds).sum();
    }
}
