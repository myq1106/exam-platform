package com.exam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 试卷-题目关联实体，对应表 paper_question。
 *
 * @author exam
 */
@Data
@TableName("paper_question")
public class PaperQuestion implements Serializable {

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 试卷 id */
    private Long paperId;

    /** 题目 id（question.id） */
    private Long questionId;

    /** 该题在本卷的分值 */
    private BigDecimal score;

    /** 题目顺序 */
    private Integer sortOrder;
}
