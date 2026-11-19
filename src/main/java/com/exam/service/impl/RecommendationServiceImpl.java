package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.ai.AiQuestionService;
import com.exam.ai.AiRecommendClient;
import com.exam.ai.dto.AiGeneratedQuestion;
import com.exam.ai.dto.AiRecommendResp;
import com.exam.entity.KnowledgePoint;
import com.exam.entity.Question;
import com.exam.mapper.ExamAnswerMapper;
import com.exam.service.KnowledgePointService;
import com.exam.service.QuestionService;
import com.exam.service.RecommendationService;
import com.exam.util.RecommendSelector;
import com.exam.util.SecurityUtil;
import com.exam.vo.KnowledgeMasteryVO;
import com.exam.vo.QuestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 个性化习题推荐 Service 实现。
 *
 * <p>推荐流程：
 * <ol>
 *     <li>根据学生客观题作答明细计算知识点掌握度，找出掌握度低于 60% 的薄弱知识点；</li>
 *     <li>从已审核题库中取出客观题作为候选；</li>
 *     <li>优先调用 ai-service 的 /recommend 接口（大模型选题 + 薄弱点缺口生成新题），
 *         未启用或失败时降级为本地算法 {@link RecommendSelector}。</li>
 * </ol>
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {

    /** 薄弱知识点阈值：掌握度低于 60% */
    private static final BigDecimal WEAK_THRESHOLD = new BigDecimal("60");

    private final QuestionService questionService;
    private final KnowledgePointService knowledgePointService;
    private final ExamAnswerMapper examAnswerMapper;
    private final AiRecommendClient aiRecommendClient;
    private final AiQuestionService aiQuestionService;

    @Override
    public List<QuestionVO> recommendQuestions(int count) {
        Long studentId = SecurityUtil.getCurrentUserId();

        List<Long> weakIds = examAnswerMapper.selectKnowledgeMasteryByStudentId(studentId).stream()
                .filter(this::isWeak)
                .map(KnowledgeMasteryVO::getKnowledgeId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        List<Question> candidates = questionService.list(new LambdaQueryWrapper<Question>()
                .eq(Question::getReviewStatus, 1)
                .in(Question::getQuestionType, 1, 2));

        List<Long> selectedIds;
        List<AiGeneratedQuestion> generated;

        Optional<AiRecommendResp> aiResp = aiRecommendClient
                .recommend(aiQuestionService.toAiQuestions(candidates), weakIds, count);
        if (aiResp.isPresent() && hasAnyResult(aiResp.get())) {
            selectedIds = aiResp.get().selectedIds() == null ? List.of() : aiResp.get().selectedIds();
            generated = aiResp.get().generated() == null ? List.of() : aiResp.get().generated();
        } else {
            // 未启用 / 调用失败 / 结果为空：降级为本地算法
            selectedIds = RecommendSelector.select(candidates, weakIds, count);
            generated = List.of();
        }

        Map<Long, QuestionVO> voById = candidates.stream()
                .filter(q -> q.getId() != null)
                .collect(Collectors.toMap(Question::getId, this::toVO, (a, b) -> a));

        List<QuestionVO> result = new ArrayList<>(selectedIds.stream()
                .map(voById::get)
                .filter(Objects::nonNull)
                .toList());

        // AI 生成的新题落库（待审核），追加到推荐结果
        if (!generated.isEmpty()) {
            List<Question> saved = aiQuestionService.persistGenerated(generated, null);
            saved.forEach(q -> result.add(toVO(q)));
        }
        return result;
    }

    private boolean hasAnyResult(AiRecommendResp resp) {
        return (resp.selectedIds() != null && !resp.selectedIds().isEmpty())
                || (resp.generated() != null && !resp.generated().isEmpty());
    }

    /**
     * 判断知识点是否为薄弱点：客观题掌握度（正确率）低于 60%。
     */
    private boolean isWeak(KnowledgeMasteryVO mastery) {
        if (mastery.getTotalCount() == null || mastery.getTotalCount() <= 0) {
            return false;
        }
        int correct = mastery.getCorrectCount() == null ? 0 : mastery.getCorrectCount();
        return BigDecimal.valueOf(correct).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(mastery.getTotalCount()), 2, RoundingMode.HALF_UP)
                .compareTo(WEAK_THRESHOLD) < 0;
    }

    private QuestionVO toVO(Question question) {
        QuestionVO vo = new QuestionVO();
        BeanUtil.copyProperties(question, vo);
        KnowledgePoint knowledgePoint = knowledgePointService.getById(question.getKnowledgeId());
        if (knowledgePoint != null) {
            vo.setKnowledgeName(knowledgePoint.getName());
        }
        return vo;
    }
}
