package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 成就视图对象（含当前用户解锁状态）。
 *
 * @author exam
 */
@Data
public class AchievementVO implements Serializable {

    /** 成就 id */
    private Long id;

    /** 成就编码 */
    private String code;

    /** 成就名称 */
    private String name;

    /** 成就说明 */
    private String description;

    /** 图标（emoji） */
    private String icon;

    /** 条件类型 */
    private Integer conditionType;

    /** 达成阈值 */
    private Integer conditionValue;

    /** 解锁奖励积分 */
    private Integer rewardPoints;

    /** 当前用户是否已解锁 */
    private Boolean unlocked;

    /** 解锁时间（未解锁为 null） */
    private LocalDateTime unlockedTime;
}
