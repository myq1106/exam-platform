package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.dto.req.PracticeReq;
import com.exam.entity.ClassStudent;
import com.exam.entity.KnowledgePoint;
import com.exam.entity.Paper;
import com.exam.entity.PaperQuestion;
import com.exam.entity.Question;
import com.exam.exception.BusinessException;
import com.exam.mapper.ClassStudentMapper;
import com.exam.service.ExamRecordService;
import com.exam.service.KnowledgePointService;
import com.exam.service.PaperQuestionService;
import com.exam.service.PaperService;
import com.exam.service.PracticeService;
import com.exam.service.QuestionService;
import com.exam.service.RecommendationService;
import com.exam.util.SecurityUtil;
import com.exam.vo.PaperDetailVO;
import com.exam.vo.QuestionVO;
import com.exam.vo.WrongQuestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 学生自主练习 Service 实现：练习卷复用 paper / paper_question 存储，source=1 标记为学生自练。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class PracticeServiceImpl implements PracticeService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM-dd");
    private static final int MAX_PRACTICE_COUNT = 50;

    private final PaperService paperService;
    private final PaperQuestionService paperQuestionService;
    private final QuestionService questionService;
    private final KnowledgePointService knowledgePointService;
    private final ExamRecordService examRecordService;
    private final ClassStudentMapper classStudentMapper;
    private final RecommendationService recommendationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperDetailVO chapterPractice(PracticeReq req) {
        int count = normalizeCount(req.getCount());
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                .eq(Question::getReviewStatus, 1)
                .eq(req.getKnowledgeId() != null, Question::getKnowledgeId, req.getKnowledgeId())
                .eq(req.getDifficulty() != null, Question::getDifficulty, req.getDifficulty());
        List<Question> pool = questionService.list(wrapper);
        if (pool.isEmpty()) {
            throw new BusinessException("当前章节暂无可用题目");
        }
        String chapterName = "全部章节";
        if (req.getKnowledgeId() != null) {
            KnowledgePoint kp = knowledgePointService.getById(req.getKnowledgeId());
            if (kp != null) {
                chapterName = kp.getName();
            }
        }
        String paperName = "章节练习 · " + chapterName + " " + LocalDate.now().format(DATE_FORMAT);
        return createPracticePaper(paperName, pickRandom(pool, count));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperDetailVO dailyPractice() {
        List<Question> pool = questionService.list(new LambdaQueryWrapper<Question>()
                .eq(Question::getReviewStatus, 1));
        if (pool.isEmpty()) {
            throw new BusinessException("题库暂无可用题目");
        }
        String paperName = "每日一练 " + LocalDate.now().format(DATE_FORMAT);
        return createPracticePaper(paperName, pickRandom(pool, 10));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperDetailVO wrongPractice() {
        List<WrongQuestionVO> wrongQuestions = examRecordService.listWrongQuestions();
        if (wrongQuestions.isEmpty()) {
            throw new BusinessException("错题本为空，继续保持");
        }
        List<Long> questionIds = wrongQuestions.stream()
                .map(WrongQuestionVO::getQuestionId)
                .distinct()
                .limit(MAX_PRACTICE_COUNT)
                .toList();
        List<Question> questions = questionService.listByIds(questionIds);
        if (questions.isEmpty()) {
            throw new BusinessException("错题对应的题目已不存在");
        }
        Collections.shuffle(questions, RANDOM);
        String paperName = "错题重练 " + LocalDate.now().format(DATE_FORMAT);
        return createPracticePaper(paperName, questions);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperDetailVO recommendPractice() {
        List<Long> recommendedIds = recommendationService.recommendQuestions(10).stream()
                .map(QuestionVO::getId)
                .distinct()
                .toList();
        if (recommendedIds.isEmpty()) {
            throw new BusinessException("暂无推荐题目，请先完成一些练习");
        }
        List<Question> questions = questionService.listByIds(recommendedIds).stream()
                .filter(q -> Integer.valueOf(1).equals(q.getReviewStatus()))
                .toList();
        if (questions.isEmpty()) {
            throw new BusinessException("暂无已审核的推荐题目");
        }
        String paperName = "智能推荐练习 " + LocalDate.now().format(DATE_FORMAT);
        return createPracticePaper(paperName, questions);
    }

    /**
     * 生成练习卷并返回详情。
     */
    private PaperDetailVO createPracticePaper(String paperName, List<Question> questions) {
        Long studentId = SecurityUtil.getCurrentUserId();
        Long classId = resolveStudentClassId(studentId);

        BigDecimal totalScore = questions.stream()
                .map(q -> q.getScore() == null ? BigDecimal.ZERO : q.getScore())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Paper paper = new Paper();
        paper.setPaperName(paperName);
        paper.setTeacherId(studentId);
        paper.setClassId(classId);
        paper.setPaperType(1);
        paper.setAllowRetake(1);
        paper.setMaxAttempts(99);
        paper.setTotalScore(totalScore);
        paper.setStatus(1);
        paper.setSource(1);
        paper.setDeleted(0);
        paperService.save(paper);

        List<PaperQuestion> paperQuestions = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);
            PaperQuestion pq = new PaperQuestion();
            pq.setPaperId(paper.getId());
            pq.setQuestionId(question.getId());
            pq.setScore(question.getScore() == null ? BigDecimal.ZERO : question.getScore());
            pq.setSortOrder(i + 1);
            paperQuestions.add(pq);
        }
        paperQuestionService.saveBatch(paperQuestions);

        return paperService.getPaperDetail(paper.getId());
    }

    /**
     * 学生练习卷挂到其第一个班级下，保证复用交卷 / 详情权限校验。
     */
    private Long resolveStudentClassId(Long studentId) {
        List<ClassStudent> classStudents = classStudentMapper.selectList(
                new LambdaQueryWrapper<ClassStudent>().eq(ClassStudent::getStudentId, studentId));
        if (classStudents.isEmpty()) {
            throw new BusinessException("你还没有加入班级，请先联系教师加入班级后再练习");
        }
        return classStudents.get(0).getClassId();
    }

    private List<Question> pickRandom(List<Question> pool, int count) {
        List<Question> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled, RANDOM);
        return shuffled.subList(0, Math.min(count, shuffled.size()));
    }

    private int normalizeCount(Integer count) {
        if (count == null || count < 1) {
            return 10;
        }
        return Math.min(count, MAX_PRACTICE_COUNT);
    }
}
