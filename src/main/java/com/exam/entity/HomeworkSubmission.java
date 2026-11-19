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
 * 作业提交实体，对应表 homework_submission。
 *
 * @author exam
 */
@Data
@TableName("homework_submission")
public class HomeworkSubmission implements Serializable {

    /** 提交 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 作业 id */
    private Long homeworkId;

    /** 学生 id */
    private Long studentId;

    /** 作答内容 */
    private String content;

    /** 附件 URL */
    private String attachmentUrl;

    /** 得分 */
    private BigDecimal score;

    /** 教师评语 */
    private String comment;

    /** 状态：0 待批改 1 已批改 */
    private Integer status;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 批改时间 */
    private LocalDateTime gradeTime;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
