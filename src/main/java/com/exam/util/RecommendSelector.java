package com.exam.util;

import com.exam.entity.Question;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 本地个性化推荐兜底选择器：当 ai-service 不可用或未开启时，用纯算法替代。
 *
 * <p>排序规则与 {@code ai-service} 的 {@code /recommend} 保持一致：
 * 薄弱知识点题目优先，其次难度接近中等（3），同分按题目 id 稳定排序（保证确定性）。</p>
 *
 * @author exam
 */
public final class RecommendSelector {

    private RecommendSelector() {
    }

    /**
     * 从候选客观题中选择 {@code count} 道，返回按推荐优先级排序的题目 id 列表。
     *
     * @param candidates       候选题目（应已审核，可包含各种题型，仅客观题会被选中）
     * @param weakKnowledgeIds 薄弱知识点 id 集合，可为空
     * @param count            推荐数量
     * @return 题目 id 列表
     */
    public static List<Long> select(List<Question> candidates, List<Long> weakKnowledgeIds, int count) {
        Set<Long> weak = weakKnowledgeIds == null ? Set.of() : new HashSet<>(weakKnowledgeIds);
        return candidates.stream()
                .filter(q -> q != null && q.getQuestionType() != null
                        && (q.getQuestionType() == ObjectiveJudge.TYPE_SINGLE
                        || q.getQuestionType() == ObjectiveJudge.TYPE_MULTIPLE))
                .sorted(Comparator
                        .comparingInt((Question q) -> weak.contains(q.getKnowledgeId()) ? 0 : 1)
                        .thenComparingInt(q -> Math.abs((q.getDifficulty() == null ? 3 : q.getDifficulty()) - 3))
                        .thenComparingLong(q -> q.getId() == null ? 0L : q.getId()))
                .limit(count)
                .map(Question::getId)
                .toList();
    }
}
