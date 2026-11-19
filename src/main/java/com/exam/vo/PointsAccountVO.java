package com.exam.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 积分账户视图对象（含成长等级与今日签到状态）。
 *
 * @author exam
 */
@Data
public class PointsAccountVO implements Serializable {

    /** 用户 id */
    private Long userId;

    /** 累计积分 */
    private Integer points;

    /** 当前连续签到天数 */
    private Integer streakDays;

    /** 历史最长连续签到天数 */
    private Integer maxStreakDays;

    /** 累计签到天数 */
    private Integer totalCheckInDays;

    /** 今日是否已签到 */
    private Boolean todayCheckedIn;

    /** 成长等级（1 起） */
    private Integer level;

    /** 等级名称 */
    private String levelName;

    /** 下一等级所需积分（满级为 null） */
    private Integer nextLevelPoints;

    /** 当前等级进度 0~100 */
    private Integer levelProgress;
}
