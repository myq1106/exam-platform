package com.exam.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ObjectiveJudge} 单元测试：覆盖单选、多选（顺序无关）、简答与边界情况。
 *
 * @author exam
 */
class ObjectiveJudgeTest {

    @Test
    void singleChoice_shouldMatchExactAnswer() {
        assertTrue(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_SINGLE, "A", "A"));
        assertFalse(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_SINGLE, "A", "B"));
        // 去除首尾空白后一致视为正确
        assertTrue(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_SINGLE, "A", " A "));
    }

    @Test
    void multipleChoice_shouldMatchOrderInsensitive() {
        // 参考答案为 JSON 数组，学生作答顺序不同仍正确
        assertTrue(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_MULTIPLE, "[\"A\",\"C\"]", "[\"C\",\"A\"]"));
        // 学生作答为逗号分隔形式
        assertTrue(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_MULTIPLE, "[\"A\",\"C\"]", "A,C"));
        // 中文逗号分隔
        assertTrue(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_MULTIPLE, "[\"A\",\"C\"]", "A，C"));
        // 漏选 / 多选均判错
        assertFalse(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_MULTIPLE, "[\"A\",\"C\"]", "A"));
        assertFalse(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_MULTIPLE, "[\"A\",\"C\"]", "A,B,C"));
    }

    @Test
    void subjective_shouldNeverAutoJudge() {
        assertFalse(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_SUBJECTIVE, "封装、继承、多态", "封装、继承、多态"));
    }

    @Test
    void awardScore_shouldReturnFullOrZero() {
        BigDecimal full = new BigDecimal("5");
        assertEquals(full, ObjectiveJudge.awardScore(ObjectiveJudge.TYPE_SINGLE, "A", "A", full));
        assertEquals(BigDecimal.ZERO, ObjectiveJudge.awardScore(ObjectiveJudge.TYPE_SINGLE, "A", "B", full));
        assertEquals(BigDecimal.ZERO, ObjectiveJudge.awardScore(ObjectiveJudge.TYPE_SINGLE, "A", "A", null));
    }

    @Test
    void nullInput_shouldNotThrow() {
        assertFalse(ObjectiveJudge.isCorrect(null, "A", "A"));
        assertFalse(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_SINGLE, null, "A"));
        assertFalse(ObjectiveJudge.isCorrect(ObjectiveJudge.TYPE_MULTIPLE, null, null));
    }
}
