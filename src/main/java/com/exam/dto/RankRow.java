package com.exam.dto;

import lombok.Data;

/**
 * 积分排行聚合投影：按用户聚合的正向积分合计。
 *
 * @author exam
 */
@Data
public class RankRow {

    /** 用户 id */
    private Long userId;

    /** 正向积分合计 */
    private Integer points;
}
