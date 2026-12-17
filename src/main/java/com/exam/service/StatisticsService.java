package com.exam.service;

import com.exam.vo.ClassStatisticsVO;
import com.exam.vo.PaperRankingVO;
import com.exam.vo.PaperStatisticsVO;
import com.exam.vo.StudentReportVO;
import com.exam.vo.TrendPointVO;

import java.util.List;

/**
 * 学情统计 Service。
 *
 * @author exam
 */
public interface StatisticsService {

    /**
     * 获取某试卷的学情统计（平均分、最高分、最低分、及格率、分数段分布）。
     */
    PaperStatisticsVO getPaperStatistics(Long paperId);

    /**
     * 获取某试卷的成绩排名（按学生最新一次成绩排序，仅统计已批阅完成）。
     */
    List<PaperRankingVO> getPaperRanking(Long paperId);

    /**
     * 获取某班级的整体学情（学生数、试卷数、平均分、及格率、分布及各试卷统计）。
     */
    ClassStatisticsVO getClassStatistics(Long classId);

    /**
     * 获取学生个人学情报告（答题次数、平均分、及格率、知识点掌握度）。
     */
    StudentReportVO getStudentReport(Long studentId);

    /**
     * 获取学生最近 N 天学情趋势（按日期聚合平均分与作答次数）。
     */
    List<TrendPointVO> getStudentTrend(Long studentId, int days);

    /**
     * 导出某试卷成绩排名 CSV（含 UTF-8 BOM，可直接用 Excel 打开）。
     */
    String exportPaperRankingCsv(Long paperId);

    /**
     * 导出某试卷成绩 Excel（含客观/主观/总分、排名、状态与违规次数）。
     */
    byte[] exportPaperRankingExcel(Long paperId);

    /**
     * AI 生成学生个人学情诊断报告（自然语言，基于平均分/及格率/知识点掌握度）。
     */
    String getStudentAiReport(Long studentId);
}
