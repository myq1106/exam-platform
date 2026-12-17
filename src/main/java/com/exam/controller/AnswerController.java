package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.dto.req.AnswerSubmitReq;
import com.exam.dto.req.GradeReq;
import com.exam.service.ExamRecordService;
import com.exam.util.Result;
import com.exam.vo.AnswerDetailVO;
import com.exam.vo.AnswerRecordVO;
import com.exam.vo.SubjectiveGradeVO;
import com.exam.vo.WrongQuestionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 答题与判分接口。
 *
 * @author exam
 */
@Tag(name = "答题与判分")
@RestController
@RequestMapping("/answer")
@RequiredArgsConstructor
public class AnswerController {

    private final ExamRecordService examRecordService;

    /**
     * 学生交卷（客观题自动判分，主观题待批阅）。
     */
    @Operation(summary = "学生交卷")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:submit')")
    @PostMapping("/submit")
    public Result<AnswerRecordVO> submit(@Validated @RequestBody AnswerSubmitReq req) {
        return Result.success(examRecordService.submitPaper(req));
    }

    /**
     * 学生分页查询自己的答题记录。
     */
    @Operation(summary = "学生查询自己的答题记录")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:submit')")
    @GetMapping("/mine")
    public Result<Page<AnswerRecordVO>> mine(@RequestParam(defaultValue = "1") long pageNum,
                                             @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(examRecordService.pageMyRecords(pageNum, pageSize));
    }

    /**
     * 学生查看自己的答题记录详情。
     */
    @Operation(summary = "学生查看答题记录详情")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:submit')")
    @GetMapping("/mine/{recordId}")
    public Result<AnswerDetailVO> myDetail(@PathVariable Long recordId) {
        return Result.success(examRecordService.getMyRecordDetail(recordId));
    }

    /**
     * 教师查看某试卷下的答题记录列表。
     */
    @Operation(summary = "教师查看试卷答题记录列表")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:grade')")
    @GetMapping("/paper/{paperId}/records")
    public Result<List<AnswerRecordVO>> paperRecords(@PathVariable Long paperId) {
        return Result.success(examRecordService.listPaperRecords(paperId));
    }

    /**
     * 教师查看答题记录详情（用于批阅）。
     */
    @Operation(summary = "教师查看答题记录详情")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:grade')")
    @GetMapping("/record/{recordId}")
    public Result<AnswerDetailVO> recordDetail(@PathVariable Long recordId) {
        return Result.success(examRecordService.getRecordDetailForGrade(recordId));
    }

    /**
     * 教师批阅主观题。
     */
    @Operation(summary = "教师批阅主观题")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:grade')")
    @PostMapping("/record/{recordId}/grade")
    public Result<Void> grade(@PathVariable Long recordId, @Validated @RequestBody GradeReq req) {
        examRecordService.gradeSubjective(recordId, req);
        return Result.success();
    }

    /**
     * 学生查看自己的错题本。
     */
    @Operation(summary = "学生查看错题本")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:submit')")
    @GetMapping("/wrong")
    public Result<List<WrongQuestionVO>> wrongQuestions() {
        return Result.success(examRecordService.listWrongQuestions());
    }

    /**
     * 教师一键批阅单条答题记录（剩余主观题按满分）。
     */
    @Operation(summary = "一键批阅答题记录")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:grade')")
    @PostMapping("/record/{recordId}/auto-grade")
    public Result<Integer> autoGradeRecord(@PathVariable Long recordId) {
        return Result.success(examRecordService.autoGradeRecord(recordId));
    }

    /**
     * 教师批量批阅整张试卷（所有待批阅主观题按满分）。
     */
    @Operation(summary = "批量批阅整张试卷")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:grade')")
    @PostMapping("/paper/{paperId}/auto-grade")
    public Result<Integer> autoGradePaper(@PathVariable Long paperId) {
        return Result.success(examRecordService.autoGradePaper(paperId));
    }

    /**
     * 教师使用 AI 智能批阅单条答题记录的主观题（调用 ai-service 评分并落库）。
     */
    @Operation(summary = "AI 智能批阅主观题")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('answer:grade')")
    @PostMapping("/record/{recordId}/ai-grade")
    public Result<List<SubjectiveGradeVO>> aiGrade(@PathVariable Long recordId) {
        return Result.success(examRecordService.aiGradeSubjective(recordId));
    }
}
