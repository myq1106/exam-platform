package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 班级整体学情统计展示对象。
 *
 * @author exam
 */
@Data
public class ClassStatisticsVO implements Serializable {

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 班级学生数 */
    private Long studentCount;

    /** 班级试卷数 */
    private Long paperCount;

    /** 班级平均分（所有已批阅成绩均值） */
    private BigDecimal avgScore;

    /** 班级及格率（百分比） */
    private BigDecimal passRate;

    /** 班级分数段分布 */
    private Map<String, Integer> scoreDistribution = new LinkedHashMap<>();

    /** 班级下各试卷的学情统计 */
    private List<PaperStatisticsVO> papers;
}
