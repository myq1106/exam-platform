package com.exam.util;

import com.exam.entity.Question;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link RecommendSelector} 单元测试：覆盖薄弱知识点优先、难度排序、客观题过滤与确定性。
 *
 * @author exam
 */
class RecommendSelectorTest {

    private Question question(long id, int type, Integer difficulty, Long knowledgeId) {
        Question q = new Question();
        q.setId(id);
        q.setQuestionType(type);
        q.setDifficulty(difficulty);
        q.setKnowledgeId(knowledgeId);
        return q;
    }

    @Test
    void select_shouldPrioritizeWeakKnowledgeThenDifficulty() {
        List<Question> pool = List.of(
                question(1, 1, 5, 1L), // 薄弱 + 难度偏离
                question(2, 1, 3, 2L), // 非薄弱 + 难度适中
                question(3, 1, 3, 1L), // 薄弱 + 难度适中（最高优先级）
                question(4, 2, 1, 3L));

        List<Long> result = RecommendSelector.select(pool, List.of(1L), 3);

        assertEquals(List.of(3L, 1L, 2L), result);
    }

    @Test
    void select_shouldOnlyReturnObjectiveQuestions() {
        List<Question> pool = List.of(
                question(1, 1, 3, null),
                question(2, 3, 3, null), // 简答题应被过滤
                question(3, 2, 3, null));

        List<Long> result = RecommendSelector.select(pool, List.of(), 5);

        assertEquals(List.of(1L, 3L), result);
    }

    @Test
    void select_shouldBeDeterministicWhenNoWeakKnowledge() {
        List<Question> pool = List.of(
                question(1, 1, 5, null),
                question(2, 1, 1, null),
                question(3, 1, 3, null));

        List<Long> result = RecommendSelector.select(pool, List.of(), 5);

        assertEquals(List.of(3L, 1L, 2L), result);
    }
}
