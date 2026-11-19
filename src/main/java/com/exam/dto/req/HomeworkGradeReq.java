package com.exam.dto.req;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 教师批改作业入参。
 *
 * @author exam
 */
@Data
public class HomeworkGradeReq {

    /** 得分 */
    @NotNull(message = "得分不能为空")
    @DecimalMin(value = "0", message = "得分不能为负数")
    private BigDecimal score;

    /** 教师评语 */
    private String comment;
}
