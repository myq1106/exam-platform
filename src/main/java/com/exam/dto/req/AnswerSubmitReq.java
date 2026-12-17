package com.exam.dto.req;

import jakarta.validation.Valid;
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

    /** 考试中切屏 / 失焦次数（前端监测上报，防作弊） */
    private Integer switchCount;

    /** 是否因违规被强制交卷：0 否 1 是 */
    private Integer autoSubmit;

    /**
     * 单个题目的作答项。
     */
    @Data
    public static class AnswerItem {

        /** 题目 id */
        @NotNull(message = "题目 id 不能为空")
        private Long questionId;

        /** 作答内容：单选为选项 key（如 A），多选为 "A,C"，简答为文本；允许为空表示未作答 */
        private String answer;
    }
}
