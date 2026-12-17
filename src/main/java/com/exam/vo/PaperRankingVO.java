package com.exam.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 试卷成绩排名展示对象（学生成绩排行项）。
 *
 * @author exam
 */
@Data
public class PaperRankingVO implements Serializable {

    /** 名次，从 1 开始 */
    private Integer rank;

    /** 学生 id */
    private Long studentId;

    /** 学生姓名 */
    private String studentName;

    /** 学生账号 */
    private String studentUsername;

    /** 总分 */
    private BigDecimal totalScore;

    /** 客观题得分 */
    private BigDecimal objectiveScore;

    /** 主观题得分 */
    private BigDecimal subjectiveScore;

    /** 状态：0 待批阅 1 已完成 */
    private Integer status;

    /** 交卷时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime submitTime;

    /** 考试中切屏 / 失焦次数 */
    private Integer switchCount;

    /** 是否因违规被强制交卷：0 否 1 是 */
    private Integer autoSubmit;
}
