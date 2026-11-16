package com.exam.controller;

import com.exam.service.RecommendationService;
import com.exam.util.Result;
import com.exam.vo.QuestionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * AI 个性化习题推荐接口。
 *
 * @author exam
 */
@Tag(name = "AI 智能推荐")
@RestController
@RequestMapping("/recommend")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    /**
     * 学生获取个性化习题推荐（按薄弱知识点优先）。
     */
    @Operation(summary = "学生获取个性化习题推荐")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/questions")
    public Result<List<QuestionVO>> recommend(@RequestParam(defaultValue = "5") int count) {
        int bounded = Math.max(1, Math.min(count, 50));
        return Result.success(recommendationService.recommendQuestions(bounded));
    }
}
