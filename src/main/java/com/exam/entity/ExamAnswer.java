package com.exam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 逐题作答明细实体，对应表 exam_answer。
 *
 * @author exam
 */
@Data
@TableName("exam_answer")
public class ExamAnswer implements Serializable {

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 答题记录 id（exam_record.id） */
    private Long recordId;

    /** 试卷 id */
    private Long paperId;

    /** 题目 id */
    private Long questionId;

    /** 题型（冗余，便于判分）：1 单选 2 多选 3 简答 */
    private Integer questionType;

    /** 学生作答 */
    private String answer;

    /** 提交时参考答案快照 */
    private String standardAnswer;

    /** 该题满分 */
    private BigDecimal fullScore;

    /** 该题得分（主观题批阅前为 0） */
    private BigDecimal score;

    /** 客观题判定：1 对 0 错，主观题为 null */
    private Integer isCorrect;

    /** 判分状态：0 未判 1 已判 */
    private Integer status;

    /** 教师/AI 批阅评语（主观题） */
    private String comment;

    /** 题目顺序 */
    private Integer sortOrder;
}
