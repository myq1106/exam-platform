package com.exam.controller;

import com.exam.dto.req.CourseLessonSaveReq;
import com.exam.service.CourseLessonService;
import com.exam.util.Result;
import com.exam.vo.CourseLessonVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 课程课时接口：教师维护学习内容，学生查看（含进度）。
 *
 * @author exam
 */
@Tag(name = "课程课时")
@RestController
@RequestMapping("/lesson")
@RequiredArgsConstructor
public class CourseLessonController {

    private final CourseLessonService courseLessonService;

    @Operation(summary = "按课程列出课时")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public Result<List<CourseLessonVO>> list(@RequestParam Long courseId) {
        return Result.success(courseLessonService.listByCourse(courseId));
    }

    @Operation(summary = "课时详情")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public Result<CourseLessonVO> detail(@PathVariable Long id) {
        return Result.success(courseLessonService.getDetail(id));
    }

    @Operation(summary = "新增 / 修改课时")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping("/save")
    public Result<CourseLessonVO> save(@Validated @RequestBody CourseLessonSaveReq req) {
        return Result.success(courseLessonService.save(req));
    }

    @Operation(summary = "删除课时")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        courseLessonService.delete(id);
        return Result.success();
    }
}
