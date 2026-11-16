package com.exam.dto.req;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 学生交卷入参。
 *
 * @author exam
 */
@Data
public class AnswerSubmitReq {

    /** 试卷 id */
    @NotNull(message = "试卷不能为空")
    private Long paperId;

    /** 作答列表 */
    @Valid
    @NotEmpty(message = "作答列表不能为空")
    private List<AnswerItem> answers;

    /**
     * 单个题目的作答项。
     */
    @Data
    public static class AnswerItem {

        /** 题目 id */
        @NotNull(message = "题目 id 不能为空")
        private Long questionId;

        /** 作答内容：单选为选项 key（如 A），多选为 "A,C"，简答为文本 */
        @NotBlank(message = "作答内容不能为空")
        private String answer;
    }
}
