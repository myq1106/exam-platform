package com.exam.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.entity.KnowledgePoint;
import com.exam.service.KnowledgePointService;
import com.exam.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 知识点接口：供题库 / 组卷前端下拉选择。
 *
 * @author exam
 */
@Tag(name = "知识点")
@RestController
@RequestMapping("/knowledge")
@RequiredArgsConstructor
public class KnowledgePointController {

    private final KnowledgePointService knowledgePointService;

    /**
     * 查询全部知识点（登录即可）。
     */
    @Operation(summary = "查询知识点列表")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public Result<List<KnowledgePoint>> list() {
        return Result.success(knowledgePointService.list(
                new LambdaQueryWrapper<KnowledgePoint>().orderByAsc(KnowledgePoint::getId)));
    }
}
