package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.dto.req.AiBatchGenerateReq;
import com.exam.dto.req.QuestionBatchReviewReq;
import com.exam.dto.req.QuestionCreateReq;
import com.exam.dto.req.QuestionPageReq;
import com.exam.dto.req.QuestionReviewReq;
import com.exam.dto.req.QuestionUpdateReq;
import com.exam.entity.Question;
import com.exam.service.QuestionService;
import com.exam.util.Result;
import com.exam.vo.QuestionImportResultVO;
import com.exam.vo.QuestionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 题库管理接口。
 *
 * @author exam
 */
@Tag(name = "题库管理")
@RestController
@RequestMapping("/question")
@RequiredArgsConstructor
@Validated
public class QuestionController {

    private final QuestionService questionService;

    /**
     * 教师创建题目。
     */
    @Operation(summary = "教师创建题目")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('question:create')")
    @PostMapping("/create")
    public Result<QuestionVO> create(@Validated @RequestBody QuestionCreateReq req) {
        return Result.success(questionService.createQuestion(req));
    }

    /**
     * 分页查询题目（登录即可）。
     */
    @Operation(summary = "分页查询题目")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('question:list')")
    @GetMapping("/page")
    public Result<Page<QuestionVO>> page(@Valid QuestionPageReq req) {
        return Result.success(questionService.pageQuestions(req));
    }

    /**
     * 查看题目详情（登录即可）。
     */
    @Operation(summary = "查看题目详情")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public Result<QuestionVO> getById(@PathVariable Long id) {
        return Result.success(questionService.getQuestion(id));
    }

    /**
     * 修改题目（仅创建者或管理员）。
     */
    @Operation(summary = "修改题目")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('question:update')")
    @PutMapping("/update")
    public Result<QuestionVO> update(@Validated @RequestBody QuestionUpdateReq req) {
        return Result.success(questionService.updateQuestion(req));
    }

    /**
     * 删除题目（仅创建者或管理员）。
     */
    @Operation(summary = "删除题目")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('question:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        questionService.deleteQuestion(id);
        return Result.success();
    }

    /**
     * 审核题目（仅管理员）。
     */
    @Operation(summary = "审核题目")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PutMapping("/{id}/review")
    public Result<Void> review(@PathVariable Long id, @Validated @RequestBody QuestionReviewReq req) {
        questionService.reviewQuestion(id, req.getReviewStatus());
        return Result.success();
    }

    /**
     * 批量审核题目（仅管理员）：一键通过 / 驳回。
     */
    @Operation(summary = "批量审核题目")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PutMapping("/batch-review")
    public Result<Void> batchReview(@Validated @RequestBody QuestionBatchReviewReq req) {
        questionService.batchReview(req.getIds(), req.getReviewStatus());
        return Result.success();
    }

    /**
     * Excel 批量导入题目（教师 / 管理员）。
     */
    @Operation(summary = "Excel 批量导入题目")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('question:create')")
    @PostMapping("/import")
    public Result<QuestionImportResultVO> importExcel(@RequestParam("file") MultipartFile file) {
        return Result.success(questionService.importQuestions(file));
    }

    /**
     * 导出题目为 Excel（教师 / 管理员）。
     */
    @Operation(summary = "导出题目 Excel")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('question:list')")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(QuestionPageReq req) {
        byte[] bytes = questionService.exportQuestions(req);
        return excelResponse(bytes, "题库导出.xlsx");
    }

    /**
     * 下载题库导入模板。
     */
    @Operation(summary = "下载题库导入模板")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('question:list')")
    @GetMapping("/template")
    public ResponseEntity<byte[]> template() {
        return excelResponse(questionService.buildImportTemplate(), "题库导入模板.xlsx");
    }

    /**
     * AI 批量生成题目（教师 / 管理员），生成结果进入待审核。
     */
    @Operation(summary = "AI 批量生成题目")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('question:create')")
    @PostMapping("/ai-generate")
    public Result<Integer> aiGenerate(@Validated @RequestBody AiBatchGenerateReq req) {
        return Result.success(questionService.aiGenerateQuestions(req));
    }

    private ResponseEntity<byte[]> excelResponse(byte[] bytes, String fileName) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(disposition);
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
