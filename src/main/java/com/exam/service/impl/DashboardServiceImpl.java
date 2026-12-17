package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.dto.LoginUser;
import com.exam.entity.ClassInfo;
import com.exam.entity.ClassStudent;
import com.exam.entity.Course;
import com.exam.entity.ExamRecord;
import com.exam.entity.Homework;
import com.exam.entity.HomeworkSubmission;
import com.exam.entity.LessonTask;
import com.exam.entity.Notification;
import com.exam.entity.Paper;
import com.exam.entity.Question;
import com.exam.entity.SysRole;
import com.exam.entity.SysUser;
import com.exam.entity.SysUserRole;
import com.exam.mapper.ClassStudentMapper;
import com.exam.mapper.HomeworkSubmissionMapper;
import com.exam.mapper.LessonTaskMapper;
import com.exam.service.ClassInfoService;
import com.exam.service.CourseService;
import com.exam.service.DashboardService;
import com.exam.service.ExamRecordService;
import com.exam.service.HomeworkService;
import com.exam.service.NotificationService;
import com.exam.service.PaperService;
import com.exam.service.QuestionService;
import com.exam.service.StatisticsService;
import com.exam.service.SysRoleService;
import com.exam.service.SysUserRoleService;
import com.exam.service.SysUserService;
import com.exam.util.SecurityUtil;
import com.exam.vo.TrendPointVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 角色化数据看板 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final SysUserService sysUserService;
    private final SysRoleService sysRoleService;
    private final SysUserRoleService sysUserRoleService;
    private final ClassInfoService classInfoService;
    private final ClassStudentMapper classStudentMapper;
    private final CourseService courseService;
    private final QuestionService questionService;
    private final PaperService paperService;
    private final ExamRecordService examRecordService;
    private final HomeworkService homeworkService;
    private final HomeworkSubmissionMapper homeworkSubmissionMapper;
    private final NotificationService notificationService;
    private final StatisticsService statisticsService;
    private final LessonTaskMapper lessonTaskMapper;

    @Override
    public Map<String, Object> overview() {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        Map<String, Object> result = new LinkedHashMap<>();
        if (hasRole(loginUser, "ADMIN")) {
            result.put("role", "ADMIN");
            buildAdmin(result);
        } else if (hasRole(loginUser, "TEACHER")) {
            result.put("role", "TEACHER");
            buildTeacher(result, loginUser.getUserId());
        } else {
            result.put("role", "STUDENT");
            buildStudent(result, loginUser.getUserId());
        }
        result.put("notices", notificationService.pageMy(1, 5).getRecords());
        result.put("unread", notificationService.unreadCount());
        return result;
    }

    private void buildAdmin(Map<String, Object> result) {
        List<Map<String, Object>> cards = new ArrayList<>();
        cards.add(card("用户总数", sysUserService.count()));
        cards.add(card("教师人数", countUsersByRole("TEACHER")));
        cards.add(card("学生人数", countUsersByRole("STUDENT")));
        cards.add(card("班级总数", classInfoService.count()));
        cards.add(card("课程总数", courseService.count()));
        cards.add(card("题库题目", questionService.count()));
        cards.add(card("待审核题目", questionService.count(new LambdaQueryWrapper<Question>()
                .eq(Question::getReviewStatus, 0))));
        cards.add(card("考试记录", examRecordService.count()));
        cards.add(card("课时任务", lessonTaskMapper.selectCount(null)));
        result.put("cards", cards);

        List<ExamRecord> records = examRecordService.list(new LambdaQueryWrapper<ExamRecord>()
                .ge(ExamRecord::getCreateTime, LocalDate.now().minusDays(6).atStartOfDay())
                .orderByDesc(ExamRecord::getCreateTime));
        result.put("trend", buildTrend(records));

        List<ExamRecord> recent = examRecordService.list(new LambdaQueryWrapper<ExamRecord>()
                .orderByDesc(ExamRecord::getCreateTime).last("LIMIT 8"));
        result.put("recentRecords", mapRecords(recent));

        List<ClassInfo> classes = classInfoService.list(new LambdaQueryWrapper<ClassInfo>()
                .orderByDesc(ClassInfo::getCreateTime).last("LIMIT 10"));
        result.put("classOverview", mapClasses(classes));
    }

    private void buildTeacher(Map<String, Object> result, Long teacherId) {
        List<ClassInfo> classes = classInfoService.list(new LambdaQueryWrapper<ClassInfo>()
                .eq(ClassInfo::getTeacherId, teacherId));
        List<Long> classIds = classes.stream().map(ClassInfo::getId).toList();
        long studentCount = classIds.isEmpty() ? 0
                : classStudentMapper.selectList(new LambdaQueryWrapper<ClassStudent>()
                        .in(ClassStudent::getClassId, classIds))
                .stream().map(ClassStudent::getStudentId).distinct().count();
        List<Paper> papers = paperService.list(new LambdaQueryWrapper<Paper>()
                .eq(Paper::getTeacherId, teacherId));
        List<Long> paperIds = papers.stream().map(Paper::getId).toList();

        List<Map<String, Object>> cards = new ArrayList<>();
        cards.add(card("我的班级", classes.size()));
        cards.add(card("我的学生", studentCount));
        cards.add(card("我的课程", courseService.count(new LambdaQueryWrapper<Course>()
                .eq(Course::getTeacherId, teacherId))));
        cards.add(card("我的题目", questionService.count(new LambdaQueryWrapper<Question>()
                .eq(Question::getCreatorId, teacherId))));
        cards.add(card("我的试卷", papers.size()));
        cards.add(card("我的作业", homeworkService.count(new LambdaQueryWrapper<Homework>()
                .eq(Homework::getTeacherId, teacherId))));
        cards.add(card("待批阅", paperIds.isEmpty() ? 0 : examRecordService.count(
                new LambdaQueryWrapper<ExamRecord>()
                        .in(ExamRecord::getPaperId, paperIds)
                        .eq(ExamRecord::getStatus, 0))));
        List<Long> myCourseIds = courseService.list(new LambdaQueryWrapper<Course>()
                        .eq(Course::getTeacherId, teacherId))
                .stream().map(Course::getId).toList();
        cards.add(card("课时任务", myCourseIds.isEmpty() ? 0 : lessonTaskMapper.selectCount(
                new LambdaQueryWrapper<LessonTask>().in(LessonTask::getCourseId, myCourseIds))));
        result.put("cards", cards);

        List<ExamRecord> records = paperIds.isEmpty() ? Collections.emptyList()
                : examRecordService.list(new LambdaQueryWrapper<ExamRecord>()
                        .in(ExamRecord::getPaperId, paperIds)
                        .ge(ExamRecord::getCreateTime, LocalDate.now().minusDays(6).atStartOfDay())
                        .orderByDesc(ExamRecord::getCreateTime));
        result.put("trend", buildTrend(records));
        result.put("avgScore", avgScore(records));

        List<ExamRecord> recent = paperIds.isEmpty() ? Collections.emptyList()
                : examRecordService.list(new LambdaQueryWrapper<ExamRecord>()
                        .in(ExamRecord::getPaperId, paperIds)
                        .orderByDesc(ExamRecord::getCreateTime).last("LIMIT 8"));
        result.put("recentRecords", mapRecords(recent));
        result.put("classOverview", mapClasses(classes));
    }

    private void buildStudent(Map<String, Object> result, Long studentId) {
        List<Long> classIds = classStudentMapper.selectList(new LambdaQueryWrapper<ClassStudent>()
                        .eq(ClassStudent::getStudentId, studentId))
                .stream().map(ClassStudent::getClassId).distinct().toList();

        List<Paper> papers = classIds.isEmpty() ? Collections.emptyList()
                : paperService.list(new LambdaQueryWrapper<Paper>()
                        .in(Paper::getClassId, classIds)
                        .eq(Paper::getStatus, 1)
                        .eq(Paper::getSource, 0)
                        .orderByDesc(Paper::getCreateTime));
        List<ExamRecord> myRecords = examRecordService.list(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getStudentId, studentId)
                .orderByDesc(ExamRecord::getCreateTime));
        Set<Long> takenPaperIds = myRecords.stream().map(ExamRecord::getPaperId).collect(Collectors.toSet());
        long pendingExams = papers.stream().filter(paper -> !takenPaperIds.contains(paper.getId())).count();

        List<Homework> homeworks = classIds.isEmpty() ? Collections.emptyList()
                : homeworkService.list(new LambdaQueryWrapper<Homework>()
                        .in(Homework::getClassId, classIds)
                        .eq(Homework::getStatus, 1));
        Set<Long> submittedHomeworkIds = homeworkSubmissionMapper.selectList(
                        new LambdaQueryWrapper<HomeworkSubmission>()
                                .eq(HomeworkSubmission::getStudentId, studentId))
                .stream().map(HomeworkSubmission::getHomeworkId).collect(Collectors.toSet());
        long pendingHomeworks = homeworks.stream()
                .filter(homework -> !submittedHomeworkIds.contains(homework.getId())).count();
        long wrongCount = examRecordService.listWrongQuestions().size();

        List<Map<String, Object>> cards = new ArrayList<>();
        cards.add(card("待完成考试", pendingExams));
        cards.add(card("已完成考试", myRecords.stream()
                .filter(record -> Integer.valueOf(1).equals(record.getStatus())).count()));
        cards.add(card("平均分", avgScore(myRecords)));
        cards.add(card("待交作业", pendingHomeworks));
        cards.add(card("错题数", wrongCount));
        cards.add(card("未读消息", notificationService.unreadCount()));
        result.put("cards", cards);

        result.put("trend", statisticsService.getStudentTrend(studentId, 7));
        result.put("recentRecords", mapRecords(myRecords.stream().limit(8).toList()));
        result.put("upcoming", papers.stream().limit(6).map(paper -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", paper.getId());
            item.put("paperName", paper.getPaperName());
            item.put("paperType", paper.getPaperType());
            item.put("startTime", paper.getStartTime());
            item.put("endTime", paper.getEndTime());
            item.put("limitMinutes", paper.getLimitMinutes());
            item.put("totalScore", paper.getTotalScore());
            item.put("finished", takenPaperIds.contains(paper.getId()));
            return item;
        }).toList());
    }

    private long countUsersByRole(String roleKey) {
        SysRole role = sysRoleService.getOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, roleKey), false);
        if (role == null) {
            return 0;
        }
        return sysUserRoleService.count(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getRoleId, role.getId()));
    }

    private List<Map<String, Object>> mapClasses(List<ClassInfo> classes) {
        if (classes.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> teacherIds = classes.stream().map(ClassInfo::getTeacherId).distinct().toList();
        Map<Long, SysUser> teachers = teacherIds.isEmpty() ? Collections.emptyMap()
                : sysUserService.listByIds(teacherIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        return classes.stream().map(classInfo -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", classInfo.getId());
            item.put("className", classInfo.getClassName());
            item.put("inviteCode", classInfo.getInviteCode());
            item.put("studentCount", classStudentMapper.selectCount(new LambdaQueryWrapper<ClassStudent>()
                    .eq(ClassStudent::getClassId, classInfo.getId())));
            SysUser teacher = teachers.get(classInfo.getTeacherId());
            if (teacher != null) {
                item.put("teacherName", teacher.getRealName());
            }
            return item;
        }).toList();
    }

    private List<Map<String, Object>> mapRecords(List<ExamRecord> records) {
        if (records.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> paperIds = records.stream().map(ExamRecord::getPaperId).distinct().toList();
        Map<Long, Paper> papers = paperService.listByIds(paperIds).stream()
                .collect(Collectors.toMap(Paper::getId, Function.identity(), (a, b) -> a));
        List<Long> studentIds = records.stream().map(ExamRecord::getStudentId).distinct().toList();
        Map<Long, SysUser> students = sysUserService.listByIds(studentIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        return records.stream().map(record -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", record.getId());
            item.put("paperId", record.getPaperId());
            Paper paper = papers.get(record.getPaperId());
            item.put("paperName", paper == null ? "-" : paper.getPaperName());
            SysUser student = students.get(record.getStudentId());
            item.put("studentName", student == null ? "-"
                    : Objects.toString(student.getRealName(), student.getUsername()));
            item.put("totalScore", record.getTotalScore());
            item.put("status", record.getStatus());
            item.put("submitTime", record.getSubmitTime());
            return item;
        }).toList();
    }

    private List<TrendPointVO> buildTrend(List<ExamRecord> records) {
        Map<LocalDate, List<ExamRecord>> grouped = records.stream()
                .filter(record -> record.getCreateTime() != null)
                .collect(Collectors.groupingBy(record -> record.getCreateTime().toLocalDate()));
        List<TrendPointVO> points = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            List<ExamRecord> daily = grouped.getOrDefault(date, Collections.emptyList());
            TrendPointVO point = new TrendPointVO();
            point.setDate(date.toString());
            point.setAttemptCount((long) daily.size());
            point.setAvgScore(avgScore(daily));
            points.add(point);
        }
        return points;
    }

    private BigDecimal avgScore(List<ExamRecord> records) {
        List<BigDecimal> scores = records.stream()
                .filter(record -> Integer.valueOf(1).equals(record.getStatus()))
                .map(ExamRecord::getTotalScore)
                .filter(Objects::nonNull)
                .toList();
        if (scores.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(scores.size()), 1, RoundingMode.HALF_UP);
    }

    private Map<String, Object> card(String label, Number value) {
        Map<String, Object> card = new LinkedHashMap<>();
        card.put("label", label);
        card.put("value", value);
        return card;
    }

    private boolean hasRole(LoginUser loginUser, String role) {
        return loginUser.getRoles() != null && loginUser.getRoles().contains(role);
    }
}
