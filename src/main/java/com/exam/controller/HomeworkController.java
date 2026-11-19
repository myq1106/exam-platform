package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.dto.req.HomeworkGradeReq;
import com.exam.dto.req.HomeworkSaveReq;
import com.exam.dto.req.HomeworkSubmitReq;
import com.exam.service.HomeworkService;
import com.exam.util.Result;
import com.exam.vo.HomeworkSubmissionVO;
import com.exam.vo.HomeworkVO;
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
 * 作业管理接口（教师发布批改，学生提交）。
 *
 * @author exam
 */
@Tag(name = "作业管理")
@RestController
@RequestMapping("/homework")
@RequiredArgsConstructor
public class HomeworkController {

    private final HomeworkService homeworkService;

    @Operation(summary = "分页查询作业")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/page")
    public Result<Page<HomeworkVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                         @RequestParam(defaultValue = "10") long pageSize,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer status) {
        return Result.success(homeworkService.pageHomeworks(keyword, status, pageNum, pageSize));
    }

    @Operation(summary = "新增 / 修改作业")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping("/save")
    public Result<HomeworkVO> save(@Validated @RequestBody HomeworkSaveReq req) {
        return Result.success(homeworkService.saveHomework(req));
    }

    @Operation(summary = "发布作业")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping("/{id}/publish")
    public Result<Void> publish(@PathVariable Long id) {
        homeworkService.publishHomework(id);
        return Result.success();
    }

    @Operation(summary = "删除作业")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        homeworkService.deleteHomework(id);
        return Result.success();
    }

    @Operation(summary = "学生提交作业")
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/{id}/submit")
    public Result<Void> submit(@PathVariable Long id, @Validated @RequestBody HomeworkSubmitReq req) {
        homeworkService.submitHomework(id, req);
        return Result.success();
    }

    @Operation(summary = "查看作业提交列表")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @GetMapping("/{id}/submissions")
    public Result<List<HomeworkSubmissionVO>> submissions(@PathVariable Long id) {
        return Result.success(homeworkService.listSubmissions(id));
    }

    @Operation(summary = "批改作业")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping("/{id}/submission/{submissionId}/grade")
    public Result<Void> grade(@PathVariable Long id, @PathVariable Long submissionId,
                              @Validated @RequestBody HomeworkGradeReq req) {
        homeworkService.gradeSubmission(id, submissionId, req);
        return Result.success();
    }
}
