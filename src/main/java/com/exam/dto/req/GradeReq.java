package com.exam.dto.req;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 教师批阅主观题入参。
 *
 * @author exam
 */
@Data
public class GradeReq {

    /** 需要批阅的主观题得分列表 */
    @Valid
    @NotEmpty(message = "批阅列表不能为空")
    private List<GradeItem> items;

    /**
     * 单个题目批阅项。
     */
    @Data
    public static class GradeItem {

        /** 作答明细 id（exam_answer.id） */
        @NotNull(message = "作答明细 id 不能为空")
        private Long answerId;

        /** 该题得分 */
        @NotNull(message = "得分不能为空")
        @DecimalMin(value = "0", message = "得分不能小于 0")
        private BigDecimal score;

        /** 批阅评语（可选） */
        @Size(max = 512, message = "评语不能超过 512 字")
        private String comment;
    }
}
