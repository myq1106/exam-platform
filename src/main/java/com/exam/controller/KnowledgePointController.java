package com.exam.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.dto.req.KnowledgeSaveReq;
import com.exam.entity.KnowledgePoint;
import com.exam.entity.Question;
import com.exam.exception.BusinessException;
import com.exam.service.KnowledgePointService;
import com.exam.service.QuestionService;
import com.exam.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
 * 知识点接口：题库选择 + 知识点管理。
 *
 * @author exam
 */
@Tag(name = "知识点")
@RestController
@RequestMapping("/knowledge")
@RequiredArgsConstructor
public class KnowledgePointController {

    private final KnowledgePointService knowledgePointService;
    private final QuestionService questionService;

    /**
     * 查询全部知识点（登录即可）。
     */
    @Operation(summary = "查询知识点列表")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public Result<List<KnowledgePoint>> list(@RequestParam(required = false) Long courseId) {
        return Result.success(knowledgePointService.list(
                new LambdaQueryWrapper<KnowledgePoint>()
                        .eq(courseId != null, KnowledgePoint::getCourseId, courseId)
                        .orderByAsc(KnowledgePoint::getSortOrder)
                        .orderByAsc(KnowledgePoint::getId)));
    }

    /**
     * 新增知识点（教师 / 管理员）。
     */
    @Operation(summary = "新增知识点")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping("/create")
    public Result<KnowledgePoint> create(@Validated @RequestBody KnowledgeSaveReq req) {
        if (existsName(req.getName(), null)) {
            throw new BusinessException("知识点名称已存在");
        }
        KnowledgePoint knowledgePoint = new KnowledgePoint();
        knowledgePoint.setName(req.getName());
        knowledgePoint.setCourseId(req.getCourseId());
        knowledgePoint.setParentId(req.getParentId());
        knowledgePoint.setSortOrder(req.getSortOrder() == null ? 0 : req.getSortOrder());
        knowledgePoint.setDifficulty(req.getDifficulty());
        knowledgePoint.setDescription(req.getDescription());
        knowledgePointService.save(knowledgePoint);
        return Result.success(knowledgePoint);
    }

    /**
     * 修改知识点（教师 / 管理员）。
     */
    @Operation(summary = "修改知识点")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PutMapping("/update")
    public Result<KnowledgePoint> update(@Validated @RequestBody KnowledgeSaveReq req) {
        if (req.getId() == null) {
            throw new BusinessException("知识点 id 不能为空");
        }
        KnowledgePoint knowledgePoint = knowledgePointService.getById(req.getId());
        if (knowledgePoint == null) {
            throw new BusinessException("知识点不存在");
        }
        if (existsName(req.getName(), req.getId())) {
            throw new BusinessException("知识点名称已存在");
        }
        knowledgePoint.setName(req.getName());
        if (req.getCourseId() != null) {
            knowledgePoint.setCourseId(req.getCourseId());
        }
        knowledgePoint.setParentId(req.getParentId());
        if (req.getSortOrder() != null) {
            knowledgePoint.setSortOrder(req.getSortOrder());
        }
        knowledgePoint.setDifficulty(req.getDifficulty());
        if (req.getDescription() != null) {
            knowledgePoint.setDescription(req.getDescription());
        }
        knowledgePointService.updateById(knowledgePoint);
        return Result.success(knowledgePoint);
    }

    /**
     * 删除知识点（教师 / 管理员），存在题目或子知识点时不允许删除。
     */
    @Operation(summary = "删除知识点")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        KnowledgePoint knowledgePoint = knowledgePointService.getById(id);
        if (knowledgePoint == null) {
            throw new BusinessException("知识点不存在");
        }
        long questionCount = questionService.count(new LambdaQueryWrapper<Question>()
                .eq(Question::getKnowledgeId, id));
        if (questionCount > 0) {
            throw new BusinessException("该知识点下还有 " + questionCount + " 道题目，无法删除");
        }
        long childCount = knowledgePointService.count(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getParentId, id));
        if (childCount > 0) {
            throw new BusinessException("该知识点下还有子知识点，无法删除");
        }
        knowledgePointService.removeById(id);
        return Result.success();
    }

    private boolean existsName(String name, Long excludeId) {
        return knowledgePointService.count(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getName, name)
                .ne(excludeId != null, KnowledgePoint::getId, excludeId)) > 0;
    }
}
