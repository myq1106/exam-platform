package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 试卷实体，对应表 paper。
 *
 * @author exam
 */
@Data
@TableName("paper")
public class Paper implements Serializable {

    /** 试卷 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 试卷名称 */
    private String paperName;

    /** 创建教师 id（sys_user.id） */
    private Long teacherId;

    /** 发布到的班级 id（class_info.id） */
    private Long classId;

    /** 试卷类型：1 练习 2 考试 */
    private Integer paperType;

    /** 开放时间 */
    private LocalDateTime startTime;

    /** 截止时间 */
    private LocalDateTime endTime;

    /** 限时分钟 */
    private Integer limitMinutes;

    /** 是否允许重考：0 否 1 是 */
    private Integer allowRetake;

    /** 最大作答次数（allowRetake=1 时生效） */
    private Integer maxAttempts;

    /** 总分 */
    private BigDecimal totalScore;

    /** 状态：0 未发布 1 已发布 */
    private Integer status;

    /** 来源：0 教师组卷 1 学生自练 */
    private Integer source;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除：0 未删除 1 已删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;
}
