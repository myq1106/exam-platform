package com.exam.controller;

import com.exam.dto.req.LearningProgressReq;
import com.exam.service.LearningService;
import com.exam.util.Result;
import com.exam.vo.CourseLearningDetailVO;
import com.exam.vo.CourseLearningVO;
import com.exam.vo.StudyDurationVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 课程学习接口（学生）：学习进度、课程学习列表、学习时长统计。
 *
 * @author exam
 */
@Tag(name = "课程学习")
@RestController
@RequestMapping("/learning")
@RequiredArgsConstructor
public class LearningController {

    private final LearningService learningService;

    @Operation(summary = "上报学习进度")
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/progress")
    public Result<Void> progress(@Validated @RequestBody LearningProgressReq req) {
        learningService.reportProgress(req);
        return Result.success();
    }

    @Operation(summary = "我的课程学习进度列表")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/my-courses")
    public Result<List<CourseLearningVO>> myCourses() {
        return Result.success(learningService.myCourses());
    }

    @Operation(summary = "课程学习详情（含课时与进度）")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/course/{courseId}")
    public Result<CourseLearningDetailVO> courseDetail(@PathVariable Long courseId) {
        return Result.success(learningService.courseDetail(courseId));
    }

    @Operation(summary = "学习时长统计")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/duration")
    public Result<StudyDurationVO> duration(@RequestParam(defaultValue = "7") int days) {
        return Result.success(learningService.duration(days));
    }
}
