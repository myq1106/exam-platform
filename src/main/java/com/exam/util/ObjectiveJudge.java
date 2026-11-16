package com.exam.util;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * 客观题自动判分工具类。
 *
 * <p>判分规则：
 * <ul>
 *     <li>单选题（type=1）：学生答案与参考答案完全一致（去除首尾空白）即正确；</li>
 *     <li>多选题（type=2）：将答案解析为选项集合后按顺序无关比较，参考答案形如 {@code ["A","C"]}，
 *         学生作答支持 {@code ["A","C"]}、{@code "A,C"} 或 {@code "A，C"}；</li>
 *     <li>简答题（type=3）：不自动判分，交由教师批阅。</li>
 * </ul>
 *
 * @author exam
 */
public final class ObjectiveJudge {

    /** 单选 */
    public static final int TYPE_SINGLE = 1;
    /** 多选 */
    public static final int TYPE_MULTIPLE = 2;
    /** 简答 */
    public static final int TYPE_SUBJECTIVE = 3;

    private ObjectiveJudge() {
    }

    /**
     * 判断客观题作答是否正确。
     *
     * @param questionType   题型
     * @param standardAnswer 参考答案
     * @param studentAnswer  学生作答
     * @return 正确返回 true；简答题或无法判定时返回 false
     */
    public static boolean isCorrect(Integer questionType, String standardAnswer, String studentAnswer) {
        if (questionType == null || standardAnswer == null) {
            return false;
        }
        if (questionType == TYPE_SINGLE) {
            return StrUtil.trimToEmpty(standardAnswer).equals(StrUtil.trimToEmpty(studentAnswer));
        }
        if (questionType == TYPE_MULTIPLE) {
            return normalizeMulti(standardAnswer).equals(normalizeMulti(studentAnswer));
        }
        return false;
    }

    /**
     * 计算客观题得分：正确得满分，错误得 0 分。
     */
    public static BigDecimal awardScore(Integer questionType, String standardAnswer,
                                        String studentAnswer, BigDecimal fullScore) {
        if (isCorrect(questionType, standardAnswer, studentAnswer)) {
            return fullScore == null ? BigDecimal.ZERO : fullScore;
        }
        return BigDecimal.ZERO;
    }

    /**
     * 将多选答案标准化为去重、排序后的选项集合。
     */
    private static List<String> normalizeMulti(String value) {
        if (StrUtil.isBlank(value)) {
            return List.of();
        }
        return parseOptions(value).stream()
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * 优先按 JSON 数组解析；解析失败则按中英文逗号切分，兼容 "A,B" 形式。
     */
    private static List<String> parseOptions(String value) {
        try {
            return JSONUtil.parseArray(value).toList(String.class);
        } catch (Exception e) {
            return Arrays.asList(value.split("[,，]"));
        }
    }
}
