package com.exam.controller;

import com.exam.dto.req.PracticeReq;
import com.exam.service.PracticeService;
import com.exam.util.Result;
import com.exam.vo.PaperDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生自主练习接口。
 *
 * @author exam
 */
@Tag(name = "学生练习")
@RestController
@RequestMapping("/practice")
@RequiredArgsConstructor
public class PracticeController {

    private final PracticeService practiceService;

    @Operation(summary = "章节练习（按知识点生成练习卷）")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:submit')")
    @PostMapping("/chapter")
    public Result<PaperDetailVO> chapter(@Validated @RequestBody PracticeReq req) {
        return Result.success(practiceService.chapterPractice(req));
    }

    @Operation(summary = "每日一练")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:submit')")
    @PostMapping("/daily")
    public Result<PaperDetailVO> daily() {
        return Result.success(practiceService.dailyPractice());
    }

    @Operation(summary = "错题重练（根据错题本生成练习卷）")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:submit')")
    @PostMapping("/wrong")
    public Result<PaperDetailVO> wrong() {
        return Result.success(practiceService.wrongPractice());
    }

    @Operation(summary = "智能推荐练习（按薄弱知识点推荐）")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:submit')")
    @PostMapping("/recommend")
    public Result<PaperDetailVO> recommend() {
        return Result.success(practiceService.recommendPractice());
    }
}
