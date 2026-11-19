package com.exam.controller;

import com.exam.service.FavoriteService;
import com.exam.util.Result;
import com.exam.vo.QuestionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 题目收藏接口（学生端）。
 *
 * @author exam
 */
@Tag(name = "题目收藏")
@RestController
@RequestMapping("/favorite")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @Operation(summary = "收藏/取消收藏")
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/{questionId}/toggle")
    public Result<Boolean> toggle(@PathVariable Long questionId) {
        return Result.success(favoriteService.toggle(questionId));
    }

    @Operation(summary = "查询是否已收藏")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/status/{questionId}")
    public Result<Boolean> status(@PathVariable Long questionId) {
        return Result.success(favoriteService.isFavorite(questionId));
    }

    @Operation(summary = "我的收藏列表")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/list")
    public Result<List<QuestionVO>> list() {
        return Result.success(favoriteService.listMyFavorites());
    }
}
