package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 知识点掌握度展示对象（学生个人学情报告使用）。
 *
 * @author exam
 */
@Data
public class KnowledgeMasteryVO implements Serializable {

    /** 知识点 id */
    private Long knowledgeId;

    /** 知识点名称 */
    private String knowledgeName;

    /** 客观题作答总数 */
    private Integer totalCount;

    /** 客观题答对数量 */
    private Integer correctCount;

    /** 掌握度（百分比，正确数 / 总数 * 100，保留 1 位小数） */
    private BigDecimal masteryRate;
}
