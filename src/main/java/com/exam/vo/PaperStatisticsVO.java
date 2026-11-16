package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 试卷学情统计展示对象。
 *
 * @author exam
 */
@Data
public class PaperStatisticsVO implements Serializable {

    /** 试卷 id */
    private Long paperId;

    /** 试卷名称 */
    private String paperName;

    /** 试卷总分 */
    private BigDecimal totalScore;

    /** 应考人数（班级学生数） */
    private Long studentCount;

    /** 已交卷人数（去重后的答题人数） */
    private Long submittedCount;

    /** 已批阅完成人数 */
    private Long gradedCount;

    /** 平均分 */
    private BigDecimal avgScore;

    /** 最高分 */
    private BigDecimal maxScore;

    /** 最低分 */
    private BigDecimal minScore;

    /** 及格率（百分比，得分 >= 总分 60%） */
    private BigDecimal passRate;

    /** 分数段分布，key 为分数段，value 为人数 */
    private Map<String, Integer> scoreDistribution = new LinkedHashMap<>();
}
