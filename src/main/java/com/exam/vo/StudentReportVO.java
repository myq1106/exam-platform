package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 学生个人学情报告展示对象。
 *
 * @author exam
 */
@Data
public class StudentReportVO implements Serializable {

    /** 学生 id */
    private Long studentId;

    /** 学生姓名 */
    private String studentName;

    /** 学生账号 */
    private String studentUsername;

    /** 累计答题次数（交卷次数） */
    private Long attemptCount;

    /** 参与试卷数（去重） */
    private Long paperCount;

    /** 平均得分（已批阅记录的总分均值） */
    private BigDecimal avgScore;

    /** 及格率（百分比，已批阅记录中及格占比） */
    private BigDecimal passRate;

    /** 知识点掌握度列表 */
    private List<KnowledgeMasteryVO> knowledgeMastery;
}
