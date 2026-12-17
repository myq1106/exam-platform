package com.exam.controller;

import com.exam.service.StatisticsService;
import com.exam.util.Result;
import com.exam.vo.ClassStatisticsVO;
import com.exam.vo.PaperRankingVO;
import com.exam.vo.PaperStatisticsVO;
import com.exam.vo.StudentReportVO;
import com.exam.vo.TrendPointVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 学情统计接口。
 *
 * @author exam
 */
@Tag(name = "学情统计")
@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    /**
     * 教师查看某试卷的学情统计。
     */
    @Operation(summary = "试卷学情统计")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('statistics:view')")
    @GetMapping("/paper/{paperId}")
    public Result<PaperStatisticsVO> paper(@PathVariable Long paperId) {
        return Result.success(statisticsService.getPaperStatistics(paperId));
    }

    /**
     * 教师查看某试卷的成绩排名。
     */
    @Operation(summary = "试卷成绩排名")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('statistics:view')")
    @GetMapping("/paper/{paperId}/ranking")
    public Result<List<PaperRankingVO>> ranking(@PathVariable Long paperId) {
        return Result.success(statisticsService.getPaperRanking(paperId));
    }

    /**
     * 教师查看某班级的整体学情。
     */
    @Operation(summary = "班级整体学情")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('statistics:view')")
    @GetMapping("/class/{classId}")
    public Result<ClassStatisticsVO> classStatistics(@PathVariable Long classId) {
        return Result.success(statisticsService.getClassStatistics(classId));
    }

    /**
     * 学生/教师查看学生个人学情报告（含知识点掌握度）。
     */
    @Operation(summary = "学生个人学情报告")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/student/{studentId}")
    public Result<StudentReportVO> studentReport(@PathVariable Long studentId) {
        return Result.success(statisticsService.getStudentReport(studentId));
    }

    /**
     * 学生学情趋势（按日期聚合）。
     */
    @Operation(summary = "学生学情趋势")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/student/{studentId}/trend")
    public Result<List<TrendPointVO>> studentTrend(@PathVariable Long studentId,
                                                   @RequestParam(defaultValue = "14") int days) {
        return Result.success(statisticsService.getStudentTrend(studentId, days));
    }

    /**
     * 导出试卷成绩排名 CSV。
     */
    @Operation(summary = "导出试卷成绩 CSV")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('statistics:export')")
    @GetMapping("/paper/{paperId}/export")
    public Result<String> exportScores(@PathVariable Long paperId) {
        return Result.success(statisticsService.exportPaperRankingCsv(paperId));
    }

    /**
     * 导出试卷成绩 Excel（含排名、得分、状态与违规次数）。
     */
    @Operation(summary = "导出试卷成绩 Excel")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('statistics:export')")
    @GetMapping("/paper/{paperId}/export-xlsx")
    public ResponseEntity<byte[]> exportScoresExcel(@PathVariable Long paperId) {
        byte[] data = statisticsService.exportPaperRankingExcel(paperId);
        String fileName = "成绩_" + paperId + ".xlsx";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(data);
    }

    /**
     * AI 生成学生个人学情诊断报告（自然语言）。
     */
    @Operation(summary = "AI 学情诊断报告")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/student/{studentId}/ai-report")
    public Result<String> studentAiReport(@PathVariable Long studentId) {
        return Result.success(statisticsService.getStudentAiReport(studentId));
    }
}
