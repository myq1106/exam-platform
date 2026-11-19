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
     * 抽题结果：抽到的题目 + 各题型仍缺少的数量（key 为题型，value 为缺口数）。
     */
    public record SelectionResult(List<Question> selected, Map<Integer, Integer> missing) {
    }

    /**
     * 从候选题目池中按题型数量随机抽题。
     *
     * @param pool       候选题目（应已按知识点/难度等条件过滤、且已审核）
     * @param typeCounts 各题型需要抽取的数量，key 为题型的 int 值
     * @param random     随机源（便于测试注入固定种子）
     * @return 抽取到的题目，按题型升序排列
     * @throws BusinessException 任一题型候选题目不足时抛出
     */
    public static List<Question> select(List<Question> pool, Map<Integer, Integer> typeCounts, Random random) {
        SelectionResult result = selectWithGaps(pool, typeCounts, random);
        if (!result.missing().isEmpty()) {
            Map.Entry<Integer, Integer> first = result.missing().entrySet().iterator().next();
            int need = typeCounts.getOrDefault(first.getKey(), 0);
            throw new BusinessException("题库中「" + typeName(first.getKey()) + "」题目不足："
                    + "需要 " + need + " 道，实际仅 " + (need - first.getValue()) + " 道");
        }
        return result.selected();
    }

    /**
     * 从候选题目池中按题型数量随机抽题，题库不足时不抛异常，而是返回各题型缺口。
     *
     * <p>供「题库不足时调用 AI 生成题目补足缺口」的流程使用。</p>
     *
     * @param pool       候选题目（应已按知识点/难度等条件过滤、且已审核）
     * @param typeCounts 各题型需要抽取的数量，key 为题型的 int 值
     * @param random     随机源（便于测试注入固定种子）
     * @return 抽到的题目（按题型升序）与缺口数量
     */
    public static SelectionResult selectWithGaps(List<Question> pool, Map<Integer, Integer> typeCounts,
                                                 Random random) {
        Map<Integer, List<Question>> byType = pool.stream()
                .filter(q -> q.getQuestionType() != null)
                .collect(Collectors.groupingBy(Question::getQuestionType, LinkedHashMap::new, Collectors.toList()));

        List<Question> result = new ArrayList<>();
        Map<Integer, Integer> missing = new LinkedHashMap<>();
        typeCounts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    int need = entry.getValue() == null ? 0 : entry.getValue();
                    if (need <= 0) {
                        return;
                    }
                    List<Question> candidates = byType.getOrDefault(entry.getKey(), List.of());
                    List<Question> shuffled = new ArrayList<>(candidates);
                    Collections.shuffle(shuffled, random);
                    int take = Math.min(need, shuffled.size());
                    result.addAll(shuffled.subList(0, take));
                    if (take < need) {
                        missing.put(entry.getKey(), need - take);
                    }
                });

        result.sort(Comparator.comparing(Question::getQuestionType, Comparator.nullsLast(Comparator.naturalOrder())));
        return new SelectionResult(result, missing);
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
