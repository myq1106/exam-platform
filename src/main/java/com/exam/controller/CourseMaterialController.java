package com.exam.controller;

import com.exam.dto.req.CourseMaterialSaveReq;
import com.exam.service.CourseMaterialService;
import com.exam.util.Result;
import com.exam.vo.CourseMaterialVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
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
 * 课程资料接口。
 *
 * @author exam
 */
@Tag(name = "课程资料")
@RestController
@RequestMapping("/material")
@RequiredArgsConstructor
public class CourseMaterialController {

    private final CourseMaterialService courseMaterialService;

    @Operation(summary = "课程资料列表")
    @GetMapping("/list")
    public Result<List<CourseMaterialVO>> list(@RequestParam Long courseId) {
        return Result.success(courseMaterialService.listByCourse(courseId));
    }

    @Operation(summary = "上传课程资料")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping("/save")
    public Result<Void> save(@Valid @RequestBody CourseMaterialSaveReq req) {
        courseMaterialService.saveMaterial(req);
        return Result.success();
    }

    @Operation(summary = "删除课程资料")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        courseMaterialService.deleteMaterial(id);
        return Result.success();
    }
}
