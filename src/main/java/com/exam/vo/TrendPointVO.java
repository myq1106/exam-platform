package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 学情趋势数据点（按日期聚合）。
 *
 * @author exam
 */
@Data
public class TrendPointVO implements Serializable {

    /** 日期 yyyy-MM-dd */
    private String date;

    /** 当日平均分 */
    private BigDecimal avgScore;

    /** 当日作答次数 */
    private Long attemptCount;
}
