package com.exam.controller;

import com.exam.dto.req.StudyPlanSaveReq;
import com.exam.service.StudyPlanService;
import com.exam.util.Result;
import com.exam.vo.StudyPlanVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生学习计划接口：设置每日目标学习时长并查看达成情况。
 *
 * @author exam
 */
@Tag(name = "学习计划")
@RestController
@RequestMapping("/study-plan")
@RequiredArgsConstructor
public class StudyPlanController {

    private final StudyPlanService studyPlanService;

    @Operation(summary = "今日学习计划")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('study-plan:use')")
    @GetMapping("/today")
    public Result<StudyPlanVO> today() {
        return Result.success(studyPlanService.today());
    }

    @Operation(summary = "最近 N 天学习计划")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('study-plan:use')")
    @GetMapping("/recent")
    public Result<List<StudyPlanVO>> recent(@RequestParam(defaultValue = "7") int days) {
        return Result.success(studyPlanService.recent(days));
    }

    @Operation(summary = "保存今日学习计划")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('study-plan:use')")
    @PostMapping("/save")
    public Result<StudyPlanVO> save(@Validated @RequestBody StudyPlanSaveReq req) {
        return Result.success(studyPlanService.save(req));
    }
}
