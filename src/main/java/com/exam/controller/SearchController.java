package com.exam.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.dto.LoginUser;
import com.exam.entity.ClassInfo;
import com.exam.entity.Course;
import com.exam.entity.Homework;
import com.exam.entity.KnowledgePoint;
import com.exam.entity.Notification;
import com.exam.entity.Paper;
import com.exam.entity.Question;
import com.exam.service.ClassInfoService;
import com.exam.service.CourseService;
import com.exam.service.HomeworkService;
import com.exam.service.KnowledgePointService;
import com.exam.service.NotificationService;
import com.exam.service.PaperService;
import com.exam.service.QuestionService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 全站搜索：按当前登录角色聚合课程、试卷、题目、知识点、作业、班级与通知。
 *
 * @author exam
 */
@Tag(name = "全站搜索")
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    /** 每个分组最多返回条数 */
    private static final int GROUP_LIMIT = 5;

    private final CourseService courseService;
    private final PaperService paperService;
    private final QuestionService questionService;
    private final KnowledgePointService knowledgePointService;
    private final HomeworkService homeworkService;
    private final ClassInfoService classInfoService;
    private final NotificationService notificationService;

    @Operation(summary = "全站搜索（按角色返回分组结果）")
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public Result<List<Map<String, Object>>> search(@RequestParam String keyword) {
        String kw = Objects.toString(keyword, "").trim();
        if (kw.isEmpty()) {
            return Result.success(List.of());
        }
        LoginUser user = SecurityUtil.getLoginUser();
        boolean admin = hasRole(user, "ADMIN");
        boolean teacher = hasRole(user, "TEACHER");
        boolean student = !admin && !teacher;
        Long userId = user.getUserId();

        List<Map<String, Object>> groups = new ArrayList<>();
        addGroup(groups, "course", "课程", searchCourses(kw, admin, teacher, student, userId));
        addGroup(groups, "paper", "试卷", searchPapers(kw, admin, teacher, student, userId));
        if (!student) {
            addGroup(groups, "question", "题目", searchQuestions(kw));
        }
        addGroup(groups, "knowledge", "知识点", searchKnowledge(kw, student));
        addGroup(groups, "homework", "作业", searchHomeworks(kw, admin, teacher, student, userId));
        addGroup(groups, "class", "班级", searchClasses(kw, admin, teacher, student, userId));
        addGroup(groups, "notification", "通知", searchNotifications(kw, userId));
        return Result.success(groups);
    }

    private List<Map<String, Object>> searchCourses(String kw, boolean admin, boolean teacher, boolean student, Long userId) {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>()
                .like(Course::getName, kw)
                .orderByDesc(Course::getCreateTime);
        if (student) {
            wrapper.eq(Course::getStatus, 1);
        } else if (teacher && !admin) {
            wrapper.eq(Course::getTeacherId, userId);
        }
        List<Course> courses = courseService.list(wrapper.last("LIMIT " + GROUP_LIMIT));
        return courses.stream()
                .map(course -> item(course.getId(), course.getName(), StrUtil.maxLength(course.getDescription(), 50),
                        student ? "/study/" + course.getId() : "/courses"))
                .toList();
    }

    private List<Map<String, Object>> searchPapers(String kw, boolean admin, boolean teacher, boolean student, Long userId) {
        if (student) {
            // 复用学生可见试卷逻辑，保证只能搜到自己班级已发布的试卷
            return paperService.listStudentPapers().stream()
                    .filter(paper -> paper.getPaperName() != null && paper.getPaperName().contains(kw))
                    .limit(GROUP_LIMIT)
                    .map(paper -> item(paper.getId(), paper.getPaperName(), "限时 " + Objects.toString(paper.getLimitMinutes(), "-")
                            + " 分钟 · 总分 " + Objects.toString(paper.getTotalScore(), "-"), "/paper/" + paper.getId()))
                    .toList();
        }
        LambdaQueryWrapper<Paper> wrapper = new LambdaQueryWrapper<Paper>()
                .like(Paper::getPaperName, kw)
                .orderByDesc(Paper::getCreateTime);
        if (teacher && !admin) {
            wrapper.eq(Paper::getTeacherId, userId);
        }
        return paperService.list(wrapper.last("LIMIT " + GROUP_LIMIT)).stream()
                .map(paper -> item(paper.getId(), paper.getPaperName(),
                        Integer.valueOf(1).equals(paper.getStatus()) ? "已发布" : "未发布", "/papers"))
                .toList();
    }

    private List<Map<String, Object>> searchQuestions(String kw) {
        return questionService.list(new LambdaQueryWrapper<Question>()
                        .like(Question::getTitle, kw)
                        .orderByDesc(Question::getCreateTime)
                        .last("LIMIT " + GROUP_LIMIT)).stream()
                .map(question -> item(question.getId(), question.getTitle(),
                        "难度 " + Objects.toString(question.getDifficulty(), "-") + " · 分值 "
                                + Objects.toString(question.getScore(), "-"), "/questions"))
                .toList();
    }

    private List<Map<String, Object>> searchKnowledge(String kw, boolean student) {
        String path = student ? "/learning" : "/knowledge";
        return knowledgePointService.list(new LambdaQueryWrapper<KnowledgePoint>()
                        .like(KnowledgePoint::getName, kw)
                        .orderByDesc(KnowledgePoint::getCreateTime)
                        .last("LIMIT " + GROUP_LIMIT)).stream()
                .map(point -> item(point.getId(), point.getName(), StrUtil.maxLength(point.getDescription(), 50), path))
                .toList();
    }

    private List<Map<String, Object>> searchHomeworks(String kw, boolean admin, boolean teacher, boolean student, Long userId) {
        LambdaQueryWrapper<Homework> wrapper = new LambdaQueryWrapper<Homework>()
                .like(Homework::getTitle, kw)
                .orderByDesc(Homework::getCreateTime);
        if (student) {
            wrapper.eq(Homework::getStatus, 1).inSql(Homework::getClassId,
                    "SELECT class_id FROM class_student WHERE student_id = " + userId);
        } else if (teacher && !admin) {
            wrapper.eq(Homework::getTeacherId, userId);
        }
        return homeworkService.list(wrapper.last("LIMIT " + GROUP_LIMIT)).stream()
                .map(homework -> item(homework.getId(), homework.getTitle(),
                        homework.getDeadline() == null ? "无截止时间" : "截止 " + homework.getDeadline(), "/homework"))
                .toList();
    }

    private List<Map<String, Object>> searchClasses(String kw, boolean admin, boolean teacher, boolean student, Long userId) {
        if (student) {
            return classInfoService.list(new LambdaQueryWrapper<ClassInfo>()
                            .like(ClassInfo::getClassName, kw)
                            .inSql(ClassInfo::getId, "SELECT class_id FROM class_student WHERE student_id = " + userId)
                            .last("LIMIT " + GROUP_LIMIT)).stream()
                    .map(classInfo -> item(classInfo.getId(), classInfo.getClassName(),
                            "邀请码：" + Objects.toString(classInfo.getInviteCode(), "-"), "/my-classes"))
                    .toList();
        }
        LambdaQueryWrapper<ClassInfo> wrapper = new LambdaQueryWrapper<ClassInfo>()
                .like(ClassInfo::getClassName, kw)
                .orderByDesc(ClassInfo::getCreateTime);
        if (teacher && !admin) {
            wrapper.eq(ClassInfo::getTeacherId, userId);
        }
        return classInfoService.list(wrapper.last("LIMIT " + GROUP_LIMIT)).stream()
                .map(classInfo -> item(classInfo.getId(), classInfo.getClassName(),
                        "邀请码：" + Objects.toString(classInfo.getInviteCode(), "-"), "/classes"))
                .toList();
    }

    private List<Map<String, Object>> searchNotifications(String kw, Long userId) {
        return notificationService.list(new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, userId)
                        .and(w -> w.like(Notification::getTitle, kw).or().like(Notification::getContent, kw))
                        .orderByDesc(Notification::getCreateTime)
                        .last("LIMIT " + GROUP_LIMIT)).stream()
                .map(notification -> item(notification.getId(), notification.getTitle(),
                        StrUtil.maxLength(notification.getContent(), 60), "/notifications"))
                .toList();
    }

    private void addGroup(List<Map<String, Object>> groups, String key, String label, List<Map<String, Object>> items) {
        if (items.isEmpty()) {
            return;
        }
        Map<String, Object> group = new LinkedHashMap<>();
        group.put("key", key);
        group.put("label", label);
        group.put("items", items);
        groups.add(group);
    }

    private Map<String, Object> item(Long id, String title, String subtitle, String path) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", id);
        item.put("title", title);
        item.put("subtitle", subtitle);
        item.put("path", path);
        return item;
    }

    private boolean hasRole(LoginUser user, String role) {
        return user.getRoles() != null && user.getRoles().contains(role);
    }
}
