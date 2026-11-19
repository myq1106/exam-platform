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
 * 积分流水实体，对应表 points_log。
 *
 * @author exam
 */
@Data
@TableName("points_log")
public class PointsLog implements Serializable {

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 类型：1 签到 2 完成考试 3 成绩奖励 4 练习 5 成就奖励 6 学习奖励 7 其它 */
    private Integer type;

    /** 变动积分（可正可负） */
    private Integer points;

    /** 变动说明 */
    private String description;

    /** 关联业务 id */
    private Long bizId;

    /** 发生时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
