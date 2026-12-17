package com.exam.controller;

import com.exam.dto.req.LessonTaskSaveReq;
import com.exam.service.LessonTaskService;
import com.exam.util.Result;
import com.exam.vo.LessonTaskVO;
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
 * 课时学习任务接口：教师设置必修/选学、建议时长与截止时间，学生查看任务完成情况。
 *
 * @author exam
 */
@Tag(name = "学习任务")
@RestController
@RequestMapping("/lesson-task")
@RequiredArgsConstructor
public class LessonTaskController {

    private final LessonTaskService lessonTaskService;

    @Operation(summary = "按课程查询学习任务")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public Result<List<LessonTaskVO>> list(@RequestParam Long courseId) {
        return Result.success(lessonTaskService.listByCourse(courseId));
    }

    @Operation(summary = "新增 / 修改学习任务")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('lesson-task:manage')")
    @PostMapping("/save")
    public Result<LessonTaskVO> save(@Validated @RequestBody LessonTaskSaveReq req) {
        return Result.success(lessonTaskService.save(req));
    }

    @Operation(summary = "删除学习任务")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('lesson-task:manage')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        lessonTaskService.delete(id);
        return Result.success();
    }
}
