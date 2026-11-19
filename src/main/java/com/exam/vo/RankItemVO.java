package com.exam.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 积分排行榜条目。
 *
 * @author exam
 */
@Data
public class RankItemVO implements Serializable {

    /** 名次（从 1 开始） */
    private Integer rank;

    /** 用户 id */
    private Long userId;

    /** 账号 */
    private String username;

    /** 姓名 */
    private String realName;

    /** 积分（或区间正向积分） */
    private Integer points;

    /** 连续签到天数 */
    private Integer streakDays;

    /** 成长等级 */
    private Integer level;

    /** 等级名称 */
    private String levelName;
}
