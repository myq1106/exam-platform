package com.exam.util;

import com.exam.entity.Question;
import com.exam.exception.BusinessException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * 智能组卷抽题器：按题型数量从候选题目中随机抽题。
 *
 * <p>抽题规则：
 * <ul>
 *     <li>按题型（1 单选 / 2 多选 / 3 简答）分别随机抽取指定数量；</li>
 *     <li>候选题目不足时抛出业务异常；</li>
 *     <li>抽题结果按题型排序，保证试卷布局稳定（单选 → 多选 → 简答）。</li>
 * </ul>
 *
 * @author exam
 */
public final class PaperAutoSelector {

    private PaperAutoSelector() {
    }

    /**
     * 从候选题目池中按题型数量随机抽题。
     *
     * @param pool       候选题目（应已按知识点/难度等条件过滤、且已审核）
     * @param typeCounts 各题型需要抽取的数量，key 为题型的 int 值
     * @param random     随机源（便于测试注入固定种子）
     * @return 抽取到的题目，按题型升序排列
     */
    public static List<Question> select(List<Question> pool, Map<Integer, Integer> typeCounts, Random random) {
        Map<Integer, List<Question>> byType = pool.stream()
                .filter(q -> q.getQuestionType() != null)
                .collect(Collectors.groupingBy(Question::getQuestionType, LinkedHashMap::new, Collectors.toList()));

        List<Question> result = new ArrayList<>();
        typeCounts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    int need = entry.getValue() == null ? 0 : entry.getValue();
                    if (need <= 0) {
                        return;
                    }
                    List<Question> candidates = byType.getOrDefault(entry.getKey(), List.of());
                    if (candidates.size() < need) {
                        throw new BusinessException("题库中「" + typeName(entry.getKey()) + "」题目不足："
                                + "需要 " + need + " 道，实际仅 " + candidates.size() + " 道");
                    }
                    List<Question> shuffled = new ArrayList<>(candidates);
                    Collections.shuffle(shuffled, random);
                    result.addAll(shuffled.subList(0, need));
                });

        result.sort(Comparator.comparing(Question::getQuestionType, Comparator.nullsLast(Comparator.naturalOrder())));
        return result;
    }

    private static String typeName(Integer type) {
        if (type == null) {
            return "未知";
        }
        return switch (type) {
            case 1 -> "单选题";
            case 2 -> "多选题";
            case 3 -> "简答题";
            default -> "题型(" + type + ")";
        };
    }
}
