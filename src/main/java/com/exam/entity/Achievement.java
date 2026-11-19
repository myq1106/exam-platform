package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 成就定义实体，对应表 achievement。
 *
 * @author exam
 */
@Data
@TableName("achievement")
public class Achievement implements Serializable {

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 成就编码（唯一） */
    private String code;

    /** 成就名称 */
    private String name;

    /** 成就说明 */
    private String description;

    /** 图标（emoji） */
    private String icon;

    /** 达成条件类型：1 累计签到 2 连续签到 3 考试次数 4 最高分 5 累计积分 6 课时数 */
    private Integer conditionType;

    /** 达成阈值 */
    private Integer conditionValue;

    /** 解锁奖励积分 */
    private Integer rewardPoints;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
