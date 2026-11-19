package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 积分账户实体，对应表 points_account。每个用户一行。
 *
 * @author exam
 */
@Data
@TableName("points_account")
public class PointsAccount implements Serializable {

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 累计积分（决定成长等级） */
    private Integer points;

    /** 当前连续签到天数 */
    private Integer streakDays;

    /** 历史最长连续签到天数 */
    private Integer maxStreakDays;

    /** 累计签到天数 */
    private Integer totalCheckInDays;

    /** 最近一次签到日期 */
    private LocalDate lastCheckInDate;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
