package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.dto.req.ClassAddStudentReq;
import com.exam.dto.req.ClassCreateReq;
import com.exam.dto.req.ClassJoinReq;
import com.exam.dto.req.ClassUpdateReq;
import com.exam.service.ClassInfoService;
import com.exam.util.Result;
import com.exam.vo.ClassStudentVO;
import com.exam.vo.ClassVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 班级管理接口。
 *
 * @author exam
 */
@Tag(name = "班级管理")
@RestController
@RequestMapping("/class")
@RequiredArgsConstructor
public class ClassController {

    private final ClassInfoService classInfoService;

    /**
     * 教师创建班级。
     */
    @Operation(summary = "教师创建班级")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('class:manage')")
    @PostMapping("/create")
    public Result<ClassVO> create(@Validated @RequestBody ClassCreateReq req) {
        return Result.success(classInfoService.createClass(req));
    }

    /**
     * 教师分页查询自己创建的班级。
     */
    @Operation(summary = "教师分页查询自己的班级")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('class:manage')")
    @GetMapping("/page")
    public Result<Page<ClassVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                      @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(classInfoService.pageMyClasses(pageNum, pageSize));
    }

    /**
     * 教师查看班级学生列表。
     */
    @Operation(summary = "教师查看班级学生列表")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('class:manage')")
    @GetMapping("/{classId}/students")
    public Result<List<ClassStudentVO>> students(@PathVariable Long classId) {
        return Result.success(classInfoService.listStudents(classId));
    }

    @Operation(summary = "修改班级信息")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('class:manage')")
    @PutMapping("/update")
    public Result<ClassVO> update(@Validated @RequestBody ClassUpdateReq req) {
        return Result.success(classInfoService.updateClass(req));
    }

    @Operation(summary = "按账号添加学生")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('class:manage')")
    @PostMapping("/{classId}/student")
    public Result<Void> addStudent(@PathVariable Long classId,
                                   @Validated @RequestBody ClassAddStudentReq req) {
        classInfoService.addStudent(classId, req.getUsername());
        return Result.success();
    }

    @Operation(summary = "将学生移出班级")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('class:manage')")
    @DeleteMapping("/{classId}/student/{studentId}")
    public Result<Void> removeStudent(@PathVariable Long classId, @PathVariable Long studentId) {
        classInfoService.removeStudent(classId, studentId);
        return Result.success();
    }

    /**
     * 学生通过邀请码加入班级。
     */
    @Operation(summary = "学生加入班级")
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/join")
    public Result<Void> join(@Validated @RequestBody ClassJoinReq req) {
        classInfoService.joinClass(req);
        return Result.success();
    }

    /**
     * 学生查看自己已加入的班级。
     */
    @Operation(summary = "学生查看我的班级")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/my")
    public Result<List<ClassVO>> myClasses() {
        return Result.success(classInfoService.listMyClasses());
    }

    /**
     * 学生主动退出班级。
     */
    @Operation(summary = "学生退出班级")
    @PreAuthorize("hasRole('STUDENT')")
    @DeleteMapping("/{classId}/leave")
    public Result<Void> leave(@PathVariable Long classId) {
        classInfoService.leaveClass(classId);
        return Result.success();
    }

    /**
     * 教师重置班级邀请码（班级号）。
     */
    @Operation(summary = "重置班级邀请码")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('class:manage')")
    @PostMapping("/{classId}/invite-code")
    public Result<ClassVO> resetInviteCode(@PathVariable Long classId) {
        return Result.success(classInfoService.resetInviteCode(classId));
    }

    /**
     * 删除班级。
     */
    @Operation(summary = "删除班级")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('class:manage')")
    @DeleteMapping("/{classId}")
    public Result<Void> delete(@PathVariable Long classId) {
        classInfoService.deleteClass(classId);
        return Result.success();
    }
}
