package com.exam.util;

import com.exam.entity.Question;
import com.exam.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link PaperAutoSelector} 单元测试：覆盖抽题数量、题型排序、候选不足与零数量边界。
 *
 * @author exam
 */
class PaperAutoSelectorTest {

    private Question question(long id, int type) {
        Question q = new Question();
        q.setId(id);
        q.setQuestionType(type);
        return q;
    }

    @Test
    void select_shouldReturnRequestedCounts() {
        List<Question> pool = List.of(
                question(1, 1), question(2, 1), question(3, 1),
                question(4, 2), question(5, 2),
                question(6, 3));

        Map<Integer, Integer> counts = new LinkedHashMap<>();
        counts.put(1, 2);
        counts.put(2, 2);
        counts.put(3, 1);

        List<Question> result = PaperAutoSelector.select(pool, counts, new Random(42));

        assertEquals(5, result.size());
        assertEquals(2, result.stream().filter(q -> q.getQuestionType() == 1).count());
        assertEquals(2, result.stream().filter(q -> q.getQuestionType() == 2).count());
        assertEquals(1, result.stream().filter(q -> q.getQuestionType() == 3).count());
    }

    @Test
    void select_shouldSortByType() {
        List<Question> pool = List.of(question(1, 3), question(2, 1), question(3, 2), question(4, 1));
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        counts.put(3, 1);
        counts.put(1, 2);
        counts.put(2, 1);

        List<Question> result = PaperAutoSelector.select(pool, counts, new Random(1));

        assertEquals(1, result.get(0).getQuestionType());
        assertEquals(1, result.get(1).getQuestionType());
        assertEquals(2, result.get(2).getQuestionType());
        assertEquals(3, result.get(3).getQuestionType());
    }

    @Test
    void select_shouldThrowWhenInsufficient() {
        List<Question> pool = List.of(question(1, 1), question(2, 1));
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        counts.put(1, 3);

        assertThrows(BusinessException.class, () -> PaperAutoSelector.select(pool, counts, new Random(1)));
    }

    @Test
    void select_shouldReturnEmptyWhenAllZero() {
        List<Question> pool = List.of(question(1, 1));
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        counts.put(1, 0);
        counts.put(2, 0);

        List<Question> result = PaperAutoSelector.select(pool, counts, new Random(1));

        assertTrue(result.isEmpty());
    }

    @Test
    void select_shouldBeDeterministicWithSameSeed() {
        List<Question> pool = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            pool.add(question(i, 1));
        }
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        counts.put(1, 5);

        List<Question> a = PaperAutoSelector.select(pool, counts, new Random(7));
        List<Question> b = PaperAutoSelector.select(pool, counts, new Random(7));

        assertEquals(a.stream().map(Question::getId).toList(), b.stream().map(Question::getId).toList());
    }
}
