package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 答题记录实体，对应表 exam_record。一次交卷对应一条记录。
 *
 * @author exam
 */
@Data
@TableName("exam_record")
public class ExamRecord implements Serializable {

    /** 答题记录 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 试卷 id */
    private Long paperId;

    /** 学生 id（sys_user.id） */
    private Long studentId;

    /** 总分（客观 + 已阅主观） */
    private BigDecimal totalScore;

    /** 客观题得分 */
    private BigDecimal objectiveScore;

    /** 主观题得分（批阅后累计） */
    private BigDecimal subjectiveScore;

    /** 状态：0 待批阅 1 已完成 */
    private Integer status;

    /** 交卷时间 */
    private LocalDateTime submitTime;

    /** 批阅完成时间 */
    private LocalDateTime gradedTime;

    /** 考试中切屏 / 失焦次数（防作弊监测） */
    private Integer switchCount;

    /** 是否因违规被强制交卷：0 否 1 是 */
    private Integer autoSubmit;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
