package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.ai.AiRecommendClient;
import com.exam.ai.dto.AiSubjectiveGradeItem;
import com.exam.ai.dto.AiSubjectiveGradeResult;
import com.exam.ai.dto.AiSubjectiveGradeResp;
import com.exam.dto.LoginUser;
import com.exam.dto.req.AnswerSubmitReq;
import com.exam.dto.req.GradeReq;
import com.exam.entity.ClassStudent;
import com.exam.entity.ExamAnswer;
import com.exam.entity.ExamRecord;
import com.exam.entity.Paper;
import com.exam.entity.PaperClass;
import com.exam.entity.Question;
import com.exam.entity.SysUser;
import com.exam.event.ExamEventPublisher;
import com.exam.exception.BusinessException;
import com.exam.mapper.ClassStudentMapper;
import com.exam.mapper.ExamAnswerMapper;
import com.exam.mapper.ExamRecordMapper;
import com.exam.mapper.PaperClassMapper;
import com.exam.mapper.PaperQuestionMapper;
import com.exam.service.ExamAnswerService;
import com.exam.service.ExamRecordService;
import com.exam.service.PaperService;
import com.exam.service.QuestionService;
import com.exam.service.SysUserService;
import com.exam.util.ObjectiveJudge;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.AnswerDetailVO;
import com.exam.vo.AnswerQuestionVO;
import com.exam.vo.AnswerRecordVO;
import com.exam.vo.PaperQuestionVO;
import com.exam.vo.SubjectiveGradeVO;
import com.exam.vo.WrongQuestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 答题记录 Service 实现：负责交卷、客观题自动判分、主观题批阅与成绩查询。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class ExamRecordServiceImpl extends ServiceImpl<ExamRecordMapper, ExamRecord> implements ExamRecordService {

    private final ExamAnswerService examAnswerService;
    private final ExamAnswerMapper examAnswerMapper;
    private final ExamRecordMapper examRecordMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final ClassStudentMapper classStudentMapper;
    private final PaperClassMapper paperClassMapper;
    private final PaperService paperService;
    private final SysUserService sysUserService;
    private final QuestionService questionService;
    private final AiRecommendClient aiRecommendClient;
    private final ExamEventPublisher examEventPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnswerRecordVO submitPaper(AnswerSubmitReq req) {
        Long studentId = SecurityUtil.getCurrentUserId();
        Paper paper = paperService.getById(req.getPaperId());
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }
        if (!Integer.valueOf(1).equals(paper.getStatus())) {
            throw new BusinessException("试卷未发布");
        }
        LocalDateTime now = LocalDateTime.now();
        if (paper.getStartTime() != null && now.isBefore(paper.getStartTime())) {
            throw new BusinessException("试卷尚未开放");
        }
        // 有效截止时间 = min(截止时间, 开放时间 + 限时分钟)，服务端兜底限时控制
        LocalDateTime deadline = paper.getEndTime();
        if (paper.getLimitMinutes() != null && paper.getStartTime() != null) {
            LocalDateTime limitedEnd = paper.getStartTime().plusMinutes(paper.getLimitMinutes());
            if (deadline == null || limitedEnd.isBefore(deadline)) {
                deadline = limitedEnd;
            }
        }
        if (deadline != null && now.isAfter(deadline)) {
            throw new BusinessException("试卷已截止");
        }
        if (!isStudentInPaperClasses(studentId, paper)) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "你不是该班级学生，无法作答");
        }
        long submitted = count(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getPaperId, paper.getId())
                .eq(ExamRecord::getStudentId, studentId));
        boolean canRetake = Integer.valueOf(1).equals(paper.getAllowRetake());
        int limit = canRetake ? Math.max(1, paper.getMaxAttempts() == null ? 1 : paper.getMaxAttempts()) : 1;
        if (submitted >= limit) {
            throw new BusinessException(canRetake ? "已达到最大作答次数" : "该试卷不允许重考");
        }

        List<PaperQuestionVO> paperQuestions = paperQuestionMapper.selectQuestionsByPaperId(paper.getId());
        if (paperQuestions.isEmpty()) {
            throw new BusinessException("试卷暂无题目");
        }
        Map<Long, String> answerMap = req.getAnswers().stream()
                .collect(Collectors.toMap(AnswerSubmitReq.AnswerItem::getQuestionId,
                        AnswerSubmitReq.AnswerItem::getAnswer, (a, b) -> a));

        ExamRecord record = new ExamRecord();
        record.setPaperId(paper.getId());
        record.setStudentId(studentId);
        record.setObjectiveScore(BigDecimal.ZERO);
        record.setSubjectiveScore(BigDecimal.ZERO);
        record.setTotalScore(BigDecimal.ZERO);
        record.setSubmitTime(now);
        // 防作弊：记录考试过程中的切屏 / 失焦次数，自动交卷标记
        int switchCount = req.getSwitchCount() == null ? 0 : Math.max(0, Math.min(req.getSwitchCount(), 999));
        record.setSwitchCount(switchCount);
        record.setAutoSubmit(Integer.valueOf(1).equals(req.getAutoSubmit()) ? 1 : 0);
        save(record);

        BigDecimal objectiveScore = BigDecimal.ZERO;
        boolean hasSubjective = false;
        List<ExamAnswer> answers = new ArrayList<>();
        for (PaperQuestionVO pq : paperQuestions) {
            String studentAnswer = answerMap.getOrDefault(pq.getQuestionId(), "");
            ExamAnswer answer = new ExamAnswer();
            answer.setRecordId(record.getId());
            answer.setPaperId(paper.getId());
            answer.setQuestionId(pq.getQuestionId());
            answer.setQuestionType(pq.getQuestionType());
            answer.setAnswer(studentAnswer);
            answer.setStandardAnswer(pq.getStandardAnswer());
            answer.setFullScore(nvl(pq.getScore()));
            answer.setSortOrder(pq.getSortOrder());

            if (pq.getQuestionType() != null && pq.getQuestionType() == ObjectiveJudge.TYPE_SUBJECTIVE) {
                if (Integer.valueOf(1).equals(paper.getSource())) {
                    // 学生自主练习不需要教师批阅：主观题按 0 分直接归档，学生可对照参考答案自评
                    answer.setStatus(1);
                    answer.setScore(BigDecimal.ZERO);
                    answer.setIsCorrect(null);
                } else {
                    answer.setStatus(0);
                    answer.setScore(BigDecimal.ZERO);
                    hasSubjective = true;
                }
            } else {
                boolean correct = ObjectiveJudge.isCorrect(pq.getQuestionType(), pq.getStandardAnswer(), studentAnswer);
                BigDecimal awarded = correct ? nvl(pq.getScore()) : BigDecimal.ZERO;
                answer.setStatus(1);
                answer.setIsCorrect(correct ? 1 : 0);
                answer.setScore(awarded);
                objectiveScore = objectiveScore.add(awarded);
            }
            answers.add(answer);
        }
        examAnswerService.saveBatch(answers);

        record.setObjectiveScore(objectiveScore);
        record.setTotalScore(objectiveScore);
        if (hasSubjective) {
            record.setStatus(0);
        } else {
            record.setStatus(1);
            record.setGradedTime(now);
        }
        updateById(record);

        examEventPublisher.publishSubmitted(record.getId(), paper.getId(), studentId, objectiveScore);

        return toRecordVO(record, paper.getPaperName());
    }

    @Override
    public Page<AnswerRecordVO> pageMyRecords(long pageNum, long pageSize) {
        Long studentId = SecurityUtil.getCurrentUserId();
        Page<ExamRecord> page = page(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<ExamRecord>()
                        .eq(ExamRecord::getStudentId, studentId)
                        .orderByDesc(ExamRecord::getSubmitTime));
        List<Long> paperIds = page.getRecords().stream().map(ExamRecord::getPaperId).distinct().toList();
        Map<Long, String> paperNames = paperIds.isEmpty() ? Collections.emptyMap()
                : paperService.listByIds(paperIds).stream()
                .collect(Collectors.toMap(Paper::getId, Paper::getPaperName, (a, b) -> a));

        Page<AnswerRecordVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream()
                .map(r -> toRecordVO(r, paperNames.get(r.getPaperId())))
                .toList());
        return voPage;
    }

    @Override
    public AnswerDetailVO getMyRecordDetail(Long recordId) {
        ExamRecord record = getById(recordId);
        if (record == null) {
            throw new BusinessException("答题记录不存在");
        }
        if (!SecurityUtil.getCurrentUserId().equals(record.getStudentId())) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能查看自己的答题记录");
        }
        return buildDetail(record, false);
    }

    @Override
    public List<AnswerRecordVO> listPaperRecords(Long paperId) {
        checkPaperOwner(paperId);
        return examRecordMapper.selectRecordsByPaperId(paperId);
    }

    @Override
    public AnswerDetailVO getRecordDetailForGrade(Long recordId) {
        ExamRecord record = getById(recordId);
        if (record == null) {
            throw new BusinessException("答题记录不存在");
        }
        checkPaperOwner(record.getPaperId());
        return buildDetail(record, true);
    }

    @Override
    public List<WrongQuestionVO> listWrongQuestions() {
        Long studentId = SecurityUtil.getCurrentUserId();
        return examAnswerMapper.selectWrongQuestionsByStudentId(studentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int autoGradeRecord(Long recordId) {
        ExamRecord record = getById(recordId);
        if (record == null) {
            throw new BusinessException("答题记录不存在");
        }
        checkPaperOwner(record.getPaperId());
        int graded = autoGradePendingAnswers(record.getId());
        if (graded > 0) {
            recomputeRecordScore(record);
        }
        return graded;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int autoGradePaper(Long paperId) {
        checkPaperOwner(paperId);
        List<ExamRecord> pendingRecords = list(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getPaperId, paperId)
                .eq(ExamRecord::getStatus, 0));
        int total = 0;
        for (ExamRecord record : pendingRecords) {
            int graded = autoGradePendingAnswers(record.getId());
            if (graded > 0) {
                recomputeRecordScore(record);
                total += graded;
            }
        }
        return total;
    }

    /**
     * 将指定记录中待批阅的主观题按满分处理。
     */
    private int autoGradePendingAnswers(Long recordId) {
        List<ExamAnswer> pending = examAnswerService.list(new LambdaQueryWrapper<ExamAnswer>()
                .eq(ExamAnswer::getRecordId, recordId)
                .eq(ExamAnswer::getQuestionType, ObjectiveJudge.TYPE_SUBJECTIVE)
                .eq(ExamAnswer::getStatus, 0));
        if (pending.isEmpty()) {
            return 0;
        }
        for (ExamAnswer answer : pending) {
            answer.setScore(nvl(answer.getFullScore()));
            answer.setStatus(1);
            answer.setIsCorrect(null);
        }
        examAnswerService.updateBatchById(pending);
        return pending.size();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void gradeSubjective(Long recordId, GradeReq req) {
        ExamRecord record = getById(recordId);
        if (record == null) {
            throw new BusinessException("答题记录不存在");
        }
        checkPaperOwner(record.getPaperId());
        if (Integer.valueOf(1).equals(record.getStatus())) {
            throw new BusinessException("该答题记录已批阅完成");
        }

        List<Long> answerIds = req.getItems().stream().map(GradeReq.GradeItem::getAnswerId).toList();
        if (answerIds.size() != new HashSet<>(answerIds).size()) {
            throw new BusinessException("批阅列表存在重复的作答明细");
        }
        List<ExamAnswer> answers = examAnswerService.listByIds(answerIds);
        if (answers.size() != answerIds.size()) {
            throw new BusinessException("存在无效的作答明细");
        }
        Map<Long, BigDecimal> scoreMap = req.getItems().stream()
                .collect(Collectors.toMap(GradeReq.GradeItem::getAnswerId, GradeReq.GradeItem::getScore, (a, b) -> a));
        Map<Long, String> commentMap = req.getItems().stream()
                .filter(item -> item.getComment() != null)
                .collect(Collectors.toMap(GradeReq.GradeItem::getAnswerId, GradeReq.GradeItem::getComment, (a, b) -> a));

        for (ExamAnswer answer : answers) {
            if (!recordId.equals(answer.getRecordId())) {
                throw new BusinessException("作答明细不属于该答题记录");
            }
            if (answer.getQuestionType() == null || answer.getQuestionType() != ObjectiveJudge.TYPE_SUBJECTIVE) {
                throw new BusinessException("仅主观题需要人工批阅");
            }
            BigDecimal score = scoreMap.get(answer.getId());
            if (score == null) {
                throw new BusinessException("得分不能为空");
            }
            if (score.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("得分不能小于 0");
            }
            if (score.compareTo(nvl(answer.getFullScore())) > 0) {
                throw new BusinessException("得分不能超过该题满分");
            }
            answer.setScore(score);
            answer.setStatus(1);
            answer.setIsCorrect(null);
            if (commentMap.containsKey(answer.getId())) {
                answer.setComment(commentMap.get(answer.getId()));
            }
        }
        examAnswerService.updateBatchById(answers);

        recomputeRecordScore(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<SubjectiveGradeVO> aiGradeSubjective(Long recordId) {
        ExamRecord record = getById(recordId);
        if (record == null) {
            throw new BusinessException("答题记录不存在");
        }
        checkPaperOwner(record.getPaperId());
        if (Integer.valueOf(1).equals(record.getStatus())) {
            throw new BusinessException("该答题记录已批阅完成");
        }

        List<ExamAnswer> pending = examAnswerService.list(new LambdaQueryWrapper<ExamAnswer>()
                .eq(ExamAnswer::getRecordId, recordId)
                .eq(ExamAnswer::getQuestionType, ObjectiveJudge.TYPE_SUBJECTIVE)
                .eq(ExamAnswer::getStatus, 0));
        if (pending.isEmpty()) {
            return List.of();
        }

        Map<Long, Question> questionMap = questionService.listByIds(
                        pending.stream().map(ExamAnswer::getQuestionId).distinct().toList())
                .stream().collect(Collectors.toMap(Question::getId, Function.identity(), (a, b) -> a));

        List<AiSubjectiveGradeItem> items = pending.stream().map(answer -> {
            Question question = questionMap.get(answer.getQuestionId());
            return new AiSubjectiveGradeItem(
                    question == null ? "" : question.getTitle(),
                    answer.getStandardAnswer(),
                    answer.getAnswer(),
                    nvl(answer.getFullScore()));
        }).toList();

        Optional<AiSubjectiveGradeResp> resp = aiRecommendClient.gradeSubjective(items);
        if (resp.isEmpty() || resp.get().results() == null || resp.get().results().size() != pending.size()) {
            throw new BusinessException("AI 评分暂不可用，请手动批阅或稍后重试");
        }

        List<AiSubjectiveGradeResult> results = resp.get().results();
        List<SubjectiveGradeVO> vos = new ArrayList<>(pending.size());
        for (int i = 0; i < pending.size(); i++) {
            ExamAnswer answer = pending.get(i);
            AiSubjectiveGradeResult r = results.get(i);
            BigDecimal score = r.score() == null ? BigDecimal.ZERO : r.score();
            score = score.max(BigDecimal.ZERO).min(nvl(answer.getFullScore()));
            answer.setScore(score);
            answer.setStatus(1);
            answer.setIsCorrect(null);
            answer.setComment(r.comment());

            Question question = questionMap.get(answer.getQuestionId());
            SubjectiveGradeVO vo = new SubjectiveGradeVO();
            vo.setAnswerId(answer.getId());
            vo.setQuestionId(answer.getQuestionId());
            vo.setTitle(question == null ? null : question.getTitle());
            vo.setStudentAnswer(answer.getAnswer());
            vo.setFullScore(nvl(answer.getFullScore()));
            vo.setScore(score);
            vo.setComment(r.comment());
            vos.add(vo);
        }
        examAnswerService.updateBatchById(pending);
        recomputeRecordScore(record);
        return vos;
    }

    /**
     * 重算答题记录总分并流转状态：主观题全部批阅完成后置为已完成。
     */
    private void recomputeRecordScore(ExamRecord record) {
        List<ExamAnswer> allAnswers = examAnswerService.list(new LambdaQueryWrapper<ExamAnswer>()
                .eq(ExamAnswer::getRecordId, record.getId()));
        BigDecimal objective = BigDecimal.ZERO;
        BigDecimal subjective = BigDecimal.ZERO;
        boolean allGraded = true;
        for (ExamAnswer answer : allAnswers) {
            if (answer.getQuestionType() != null && answer.getQuestionType() == ObjectiveJudge.TYPE_SUBJECTIVE) {
                if (answer.getStatus() != null && answer.getStatus() == 1) {
                    subjective = subjective.add(nvl(answer.getScore()));
                } else {
                    allGraded = false;
                }
            } else {
                objective = objective.add(nvl(answer.getScore()));
            }
        }
        record.setObjectiveScore(objective);
        record.setSubjectiveScore(subjective);
        record.setTotalScore(objective.add(subjective));
        if (allGraded) {
            record.setStatus(1);
            record.setGradedTime(LocalDateTime.now());
        }
        updateById(record);

        if (allGraded) {
            examEventPublisher.publishGraded(record.getId(), record.getPaperId(), record.getStudentId(),
                    record.getTotalScore());
        }
    }

    /**
     * 组装答题记录详情。
     *
     * @param record             答题记录
     * @param showStandardAnswer true 展示全部参考答案（教师批阅）；false 学生视角脱敏
     */
    private AnswerDetailVO buildDetail(ExamRecord record, boolean showStandardAnswer) {
        AnswerDetailVO vo = new AnswerDetailVO();
        BeanUtil.copyProperties(record, vo);

        Paper paper = paperService.getById(record.getPaperId());
        if (paper != null) {
            vo.setPaperName(paper.getPaperName());
        }
        SysUser student = sysUserService.getById(record.getStudentId());
        if (student != null) {
            vo.setStudentName(student.getRealName());
            vo.setStudentUsername(student.getUsername());
        }

        List<AnswerQuestionVO> questions = examAnswerMapper.selectAnswersByRecordId(record.getId());
        if (!showStandardAnswer) {
            questions.forEach(q -> {
                if (q.getStatus() == null || q.getStatus() == 0) {
                    q.setStandardAnswer(null);
                }
            });
        }
        vo.setQuestions(questions);
        return vo;
    }

    /**
     * 校验当前登录教师（或管理员）是否为试卷的创建者。
     */
    private void checkPaperOwner(Long paperId) {
        Paper paper = paperService.getById(paperId);
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
        if (!loginUser.getUserId().equals(paper.getTeacherId()) && !isAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能查看自己试卷的作答记录");
        }
    }

    /**
     * 校验学生是否属于试卷发布的任一班级（兼容历史 paper.class_id 数据）。
     */
    private boolean isStudentInPaperClasses(Long studentId, Paper paper) {
        List<Long> classIds = paperClassMapper.selectList(new LambdaQueryWrapper<PaperClass>()
                        .eq(PaperClass::getPaperId, paper.getId()))
                .stream().map(PaperClass::getClassId).distinct().toList();
        if (classIds.isEmpty() && paper.getClassId() != null && paper.getClassId() > 0) {
            classIds = List.of(paper.getClassId());
        }
        if (classIds.isEmpty()) {
            return false;
        }
        return classStudentMapper.selectCount(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getStudentId, studentId)
                .in(ClassStudent::getClassId, classIds)) > 0;
    }

    /**
     * entity -> vo，补充试卷名称。
     */
    private AnswerRecordVO toRecordVO(ExamRecord record, String paperName) {
        AnswerRecordVO vo = new AnswerRecordVO();
        BeanUtil.copyProperties(record, vo);
        vo.setPaperName(paperName);
        return vo;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
