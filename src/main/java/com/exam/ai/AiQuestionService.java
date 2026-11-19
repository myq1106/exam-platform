package com.exam.ai;

import com.exam.ai.dto.AiGeneratedQuestion;
import com.exam.ai.dto.AiQuestion;
import com.exam.entity.KnowledgePoint;
import com.exam.entity.Question;
import com.exam.service.KnowledgePointService;
import com.exam.service.QuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * ai-service 与题库之间的数据桥接：候选题目组装、生成题目落库。
 *
 * @author exam
 */
@Component
@RequiredArgsConstructor
public class AiQuestionService {

    private final QuestionService questionService;
    private final KnowledgePointService knowledgePointService;

    /**
     * 将题库实体转换为 ai-service 的候选题目（补齐知识点名称、题干）。
     */
    public List<AiQuestion> toAiQuestions(List<Question> questions) {
        Map<Long, String> nameById = knowledgePointService.list().stream()
                .filter(kp -> kp.getId() != null)
                .collect(Collectors.toMap(KnowledgePoint::getId, KnowledgePoint::getName, (a, b) -> a));
        return questions.stream()
                .map(q -> new AiQuestion(
                        q.getId(),
                        q.getQuestionType(),
                        q.getDifficulty(),
                        q.getKnowledgeId(),
                        q.getKnowledgeId() == null ? null : nameById.get(q.getKnowledgeId()),
                        q.getTitle(),
                        q.getScore()))
                .toList();
    }

    /**
     * 查询知识点名称，用于 AI 生成题目时提供上下文；不存在时返回 null。
     */
    public String knowledgeName(Long knowledgeId) {
        if (knowledgeId == null) {
            return null;
        }
        KnowledgePoint kp = knowledgePointService.getById(knowledgeId);
        return kp == null ? null : kp.getName();
    }

    /**
     * 将 ai-service 生成的新题目落库（review_status=0 待审核），返回带 id 的实体。
     *
     * @param generated 生成的新题目
     * @param creatorId 创建者 id（组卷为当前教师，推荐可为 null）
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Question> persistGenerated(List<AiGeneratedQuestion> generated, Long creatorId) {
        if (generated == null || generated.isEmpty()) {
            return List.of();
        }
        List<Question> list = generated.stream().map(g -> toEntity(g, creatorId)).toList();
        // 逐条保存，确保回填自增 id（调用方需要拿到真实 id）
        list.forEach(questionService::save);
        return list;
    }

    private Question toEntity(AiGeneratedQuestion g, Long creatorId) {
        Question q = new Question();
        q.setQuestionType(g.questionType());
        q.setDifficulty(g.difficulty() == null ? 3 : g.difficulty());
        q.setKnowledgeId(g.knowledgeId());
        q.setTitle(g.title());
        q.setOptions(g.options());
        // 简答题把解析合并进参考答案；客观题仅保留答案，保证自动判分（ObjectiveJudge）可用
        String answer = g.standardAnswer() == null ? "" : g.standardAnswer();
        if (Objects.equals(g.questionType(), 3) && g.analysis() != null && !g.analysis().isBlank()) {
            answer = answer + "\n\n【解析】" + g.analysis();
        }
        q.setStandardAnswer(answer);
        q.setScore(g.score() == null ? BigDecimal.ZERO : g.score());
        q.setReviewStatus(0);
        q.setCreatorId(creatorId);
        return q;
    }
}
