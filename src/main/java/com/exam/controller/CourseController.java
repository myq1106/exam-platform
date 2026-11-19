package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.dto.req.CourseSaveReq;
import com.exam.service.CourseService;
import com.exam.util.Result;
import com.exam.vo.CourseVO;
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
 * 课程管理接口（管理员 / 教师维护，学生查看）。
 *
 * @author exam
 */
@Tag(name = "课程管理")
@RestController
@RequestMapping("/course")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @Operation(summary = "分页查询课程")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/page")
    public Result<Page<CourseVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                       @RequestParam(defaultValue = "10") long pageSize,
                                       @RequestParam(required = false) String keyword) {
        return Result.success(courseService.pageCourses(keyword, pageNum, pageSize));
    }

    @Operation(summary = "课程下拉选项")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/options")
    public Result<List<CourseVO>> options() {
        return Result.success(courseService.listOptions());
    }

    @Operation(summary = "课程详情（含章节）")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public Result<CourseVO> detail(@PathVariable Long id) {
        return Result.success(courseService.getCourseDetail(id));
    }

    @Operation(summary = "新增 / 修改课程")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping("/save")
    public Result<CourseVO> save(@Validated @RequestBody CourseSaveReq req) {
        return Result.success(courseService.saveCourse(req));
    }

    @Operation(summary = "删除课程")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        courseService.deleteCourse(id);
        return Result.success();
    }
}
