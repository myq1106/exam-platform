package com.exam.service;

import com.exam.vo.ClassStatisticsVO;
import com.exam.vo.PaperRankingVO;
import com.exam.vo.PaperStatisticsVO;
import com.exam.vo.StudentReportVO;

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
}
