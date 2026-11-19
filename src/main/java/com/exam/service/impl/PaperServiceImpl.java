package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.ai.AiQuestionService;
import com.exam.ai.AiRecommendClient;
import com.exam.ai.dto.AiGeneratePaperResp;
import com.exam.ai.dto.AiGenerateQuestionsResp;
import com.exam.ai.dto.AiGeneratedQuestion;
import com.exam.ai.dto.AiPaperPlanItem;
import com.exam.dto.LoginUser;
import com.exam.dto.req.AutoPaperReq;
import com.exam.dto.req.PaperCreateReq;
import com.exam.dto.req.PaperUpdateReq;
import com.exam.entity.ClassInfo;
import com.exam.entity.ClassStudent;
import com.exam.entity.Paper;
import com.exam.entity.PaperClass;
import com.exam.entity.PaperQuestion;
import com.exam.entity.Question;
import com.exam.exception.BusinessException;
import com.exam.mapper.ClassStudentMapper;
import com.exam.mapper.PaperClassMapper;
import com.exam.mapper.PaperMapper;
import com.exam.mapper.PaperQuestionMapper;
import com.exam.service.ClassInfoService;
import com.exam.service.NotificationService;
import com.exam.service.PaperQuestionService;
import com.exam.service.PaperService;
import com.exam.service.QuestionService;
import com.exam.util.PaperAutoSelector;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.PaperDetailVO;
import com.exam.vo.PaperQuestionVO;
import com.exam.vo.PaperVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 试卷 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class PaperServiceImpl extends ServiceImpl<PaperMapper, Paper> implements PaperService {

    private final PaperQuestionService paperQuestionService;
    private final PaperQuestionMapper paperQuestionMapper;
    private final ClassStudentMapper classStudentMapper;
    private final ClassInfoService classInfoService;
    private final PaperClassMapper paperClassMapper;
    private final QuestionService questionService;
    private final AiRecommendClient aiRecommendClient;
    private final AiQuestionService aiQuestionService;
    private final NotificationService notificationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperVO createPaper(PaperCreateReq req) {
        Long teacherId = SecurityUtil.getCurrentUserId();

        List<Long> classIds = validateAndNormalizeClasses(req.getClassIds());

        if (req.getLimitMinutes() != null && req.getLimitMinutes() < 1) {
            throw new BusinessException("限时分钟必须大于 0");
        }
        if (req.getStartTime() != null && req.getEndTime() != null
                && !req.getStartTime().isBefore(req.getEndTime())) {
            throw new BusinessException("开放时间必须早于截止时间");
        }

        List<PaperCreateReq.QuestionItem> items = req.getQuestions();
        List<Long> questionIds = items.stream()
                .map(PaperCreateReq.QuestionItem::getQuestionId)
                .toList();
        if (questionIds.size() != new HashSet<>(questionIds).size()) {
            throw new BusinessException("题目列表存在重复题目");
        }
        List<Question> questions = questionService.listByIds(questionIds);
        if (questions.size() != questionIds.size()) {
            throw new BusinessException("存在无效的题目，请检查题目列表");
        }
        Set<Long> reviewedIds = questions.stream()
                .filter(q -> Integer.valueOf(1).equals(q.getReviewStatus()))
                .map(Question::getId)
                .collect(Collectors.toSet());
        if (reviewedIds.size() != questionIds.size()) {
            throw new BusinessException("存在未通过审核的题目，无法组卷");
        }

        BigDecimal totalScore = items.stream()
                .map(PaperCreateReq.QuestionItem::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Paper paper = new Paper();
        paper.setPaperName(req.getPaperName());
        paper.setTeacherId(teacherId);
        paper.setClassId(classIds.get(0));
        paper.setPaperType(req.getPaperType());
        paper.setStartTime(req.getStartTime());
        paper.setEndTime(req.getEndTime());
        paper.setLimitMinutes(req.getLimitMinutes());
        paper.setAllowRetake(req.getAllowRetake());
        paper.setTotalScore(totalScore);
        paper.setStatus(0);
        paper.setDeleted(0);
        save(paper);
        savePaperClasses(paper.getId(), classIds);

        List<PaperQuestion> paperQuestions = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            PaperCreateReq.QuestionItem item = items.get(i);
            PaperQuestion paperQuestion = new PaperQuestion();
            paperQuestion.setPaperId(paper.getId());
            paperQuestion.setQuestionId(item.getQuestionId());
            paperQuestion.setScore(item.getScore());
            paperQuestion.setSortOrder(i + 1);
            paperQuestions.add(paperQuestion);
        }
        paperQuestionService.saveBatch(paperQuestions);

        return toVO(paper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperVO autoGeneratePaper(AutoPaperReq req) {
        Long teacherId = SecurityUtil.getCurrentUserId();
        List<Long> classIds = validateAndNormalizeClasses(req.getClassIds());

        Map<Integer, Integer> typeCounts = new LinkedHashMap<>();
        typeCounts.put(1, req.getSingleCount());
        typeCounts.put(2, req.getMultipleCount());
        typeCounts.put(3, req.getSubjectiveCount());
        int totalCount = typeCounts.values().stream().mapToInt(v -> v == null ? 0 : v).sum();
        if (totalCount <= 0) {
            throw new BusinessException("请至少指定一种题型的抽题数量");
        }

        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                .eq(Question::getReviewStatus, 1)
                .in(req.getKnowledgeIds() != null && !req.getKnowledgeIds().isEmpty(),
                        Question::getKnowledgeId, req.getKnowledgeIds())
                .eq(req.getDifficulty() != null, Question::getDifficulty, req.getDifficulty());
        List<Question> pool = questionService.list(wrapper);

        List<Question> selected = selectQuestions(pool, typeCounts, req, teacherId);

        BigDecimal totalScore = selected.stream()
                .map(Question::getScore)
                .map(score -> score == null ? BigDecimal.ZERO : score)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Paper paper = new Paper();
        paper.setPaperName(req.getPaperName());
        paper.setTeacherId(teacherId);
        paper.setClassId(classIds.get(0));
        paper.setPaperType(req.getPaperType());
        paper.setStartTime(req.getStartTime());
        paper.setEndTime(req.getEndTime());
        paper.setLimitMinutes(req.getLimitMinutes());
        paper.setAllowRetake(req.getAllowRetake());
        paper.setTotalScore(totalScore);
        paper.setStatus(0);
        paper.setDeleted(0);
        save(paper);
        savePaperClasses(paper.getId(), classIds);

        List<PaperQuestion> paperQuestions = new ArrayList<>();
        for (int i = 0; i < selected.size(); i++) {
            Question question = selected.get(i);
            PaperQuestion paperQuestion = new PaperQuestion();
            paperQuestion.setPaperId(paper.getId());
            paperQuestion.setQuestionId(question.getId());
            paperQuestion.setScore(question.getScore());
            paperQuestion.setSortOrder(i + 1);
            paperQuestions.add(paperQuestion);
        }
        paperQuestionService.saveBatch(paperQuestions);

        return toVO(paper);
    }

    /**
     * 智能组卷选题：优先调用 ai-service（大模型选题 + 缺口生成新题），
     * AI 组卷未启用 / 失败 / 结果不完整时改为「本地抽题 + AI 生成补足缺口」。
     */
    private List<Question> selectQuestions(List<Question> pool, Map<Integer, Integer> typeCounts,
                                           AutoPaperReq req, Long teacherId) {
        int totalCount = typeCounts.values().stream().mapToInt(v -> v == null ? 0 : v).sum();
        int single = req.getSingleCount() == null ? 0 : req.getSingleCount();
        int multiple = req.getMultipleCount() == null ? 0 : req.getMultipleCount();
        int subjective = req.getSubjectiveCount() == null ? 0 : req.getSubjectiveCount();

        Optional<AiGeneratePaperResp> aiResp = aiRecommendClient.generatePaper(
                aiQuestionService.toAiQuestions(pool), single, multiple, subjective);
        if (aiResp.isPresent()) {
            List<Question> selected = buildSelectedFromAi(pool, aiResp.get(), teacherId);
            if (selected.size() == totalCount) {
                return selected;
            }
        }

        // 本地抽题：题库不足时不直接报错，而是拿到缺口后交给 AI 生成新题补足
        PaperAutoSelector.SelectionResult local =
                PaperAutoSelector.selectWithGaps(pool, typeCounts, new SecureRandom());
        List<Question> selected = new ArrayList<>(local.selected());
        if (!local.missing().isEmpty()) {
            selected.addAll(generateMissingQuestions(local.missing(), req, teacherId));
        }
        if (selected.size() < totalCount) {
            throw new BusinessException(buildShortageMessage(local.missing(), selected.size(), totalCount));
        }
        selected.sort(Comparator.comparing(Question::getQuestionType,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return selected;
    }

    /**
     * 题库缺口交给 AI 生成新题并落库（review_status=0 待审核）。
     *
     * @param missing 各题型缺口数量
     * @return 已落库的生成题目（可能少于缺口，调用方需再次校验总数）
     */
    private List<Question> generateMissingQuestions(Map<Integer, Integer> missing, AutoPaperReq req, Long teacherId) {
        // 仅当显式指定单一知识点时传给 AI，多知识点/不限时由 AI 自行把握
        Long knowledgeId = req.getKnowledgeIds() != null && req.getKnowledgeIds().size() == 1
                ? req.getKnowledgeIds().get(0) : null;
        String knowledgeName = aiQuestionService.knowledgeName(knowledgeId);

        List<Question> generated = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : missing.entrySet()) {
            int count = entry.getValue() == null ? 0 : entry.getValue();
            if (count <= 0) {
                continue;
            }
            Optional<AiGenerateQuestionsResp> resp = aiRecommendClient.generateQuestions(
                    entry.getKey(), count, knowledgeId, knowledgeName, req.getDifficulty());
            if (resp.isEmpty() || resp.get().generated() == null) {
                continue;
            }
            List<AiGeneratedQuestion> items = resp.get().generated().stream()
                    .filter(Objects::nonNull)
                    .limit(count)
                    .map(g -> withDefaultScore(g, entry.getKey()))
                    .toList();
            generated.addAll(aiQuestionService.persistGenerated(items, teacherId));
        }
        return generated;
    }

    /** AI 未返回分值（或返回 0）时按题型补默认分值，避免试卷总分为 0。 */
    private AiGeneratedQuestion withDefaultScore(AiGeneratedQuestion g, int questionType) {
        if (g.score() != null && g.score().compareTo(BigDecimal.ZERO) > 0) {
            return g;
        }
        BigDecimal score = switch (questionType) {
            case 1 -> BigDecimal.valueOf(5);
            case 2 -> BigDecimal.valueOf(10);
            default -> BigDecimal.valueOf(15);
        };
        return new AiGeneratedQuestion(g.questionType(), g.difficulty(), g.knowledgeId(), g.knowledgeName(),
                g.title(), g.options(), g.standardAnswer(), g.analysis(), score);
    }

    private String buildShortageMessage(Map<Integer, Integer> missing, int actual, int total) {
        StringBuilder sb = new StringBuilder("题库题目不足，且 AI 生成题目未能补足（需要 ")
                .append(total).append(" 道，实际 ").append(actual).append(" 道）");
        if (!missing.isEmpty()) {
            sb.append("；缺口：");
            sb.append(missing.entrySet().stream()
                    .map(e -> typeName(e.getKey()) + " " + e.getValue() + " 道")
                    .collect(Collectors.joining("、")));
        }
        sb.append("。请确认 ai-service 已启动并配置 DEEPSEEK_API_KEY，或补充题库题目后重试");
        return sb.toString();
    }

    private static String typeName(Integer type) {
        if (type == null) {
            return "未知题型";
        }
        return switch (type) {
            case 1 -> "单选题";
            case 2 -> "多选题";
            case 3 -> "简答题";
            default -> "题型(" + type + ")";
        };
    }

    /**
     * 将 ai-service 组卷结果还原为题题目实体：plan 命中题库题目，generated 落库后并入。
     */
    private List<Question> buildSelectedFromAi(List<Question> pool, AiGeneratePaperResp resp, Long teacherId) {
        Map<Long, Question> poolById = pool.stream()
                .filter(q -> q.getId() != null)
                .collect(Collectors.toMap(Question::getId, q -> q, (a, b) -> a));

        List<Question> selected = new ArrayList<>();
        if (resp.plan() != null) {
            for (AiPaperPlanItem item : resp.plan()) {
                if (item.questionId() == null) {
                    continue;
                }
                Question q = poolById.get(item.questionId());
                if (q != null) {
                    selected.add(q);
                }
            }
        }
        // 生成的新题落库（待审核，创建者为当前教师）
        selected.addAll(aiQuestionService.persistGenerated(resp.generated(), teacherId));

        selected.sort(Comparator.comparing(Question::getQuestionType,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return selected;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishPaper(Long id) {
        Paper paper = getById(id);
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }
        checkOwnPaper(paper);
        paper.setStatus(1);
        updateById(paper);
        notificationService.notifyPaperPublished(paper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePaper(Long id) {
        Paper paper = getById(id);
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }
        checkOwnPaper(paper);
        if (Integer.valueOf(1).equals(paper.getStatus())) {
            throw new BusinessException("已发布的试卷不可删除");
        }
        paperQuestionMapper.delete(new LambdaQueryWrapper<PaperQuestion>().eq(PaperQuestion::getPaperId, id));
        removeById(paper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperVO copyPaper(Long id) {
        Paper source = getById(id);
        if (source == null) {
            throw new BusinessException("试卷不存在");
        }
        checkOwnPaper(source);

        Paper copy = new Paper();
        BeanUtil.copyProperties(source, copy, "id", "createTime", "updateTime");
        copy.setPaperName(source.getPaperName() + "（副本）");
        copy.setStatus(0);
        copy.setDeleted(0);
        save(copy);
        savePaperClasses(copy.getId(), listPaperClassIds(id));

        List<PaperQuestion> sourceQuestions = paperQuestionMapper.selectList(
                new LambdaQueryWrapper<PaperQuestion>().eq(PaperQuestion::getPaperId, id));
        List<PaperQuestion> copies = new ArrayList<>();
        for (PaperQuestion item : sourceQuestions) {
            PaperQuestion pq = new PaperQuestion();
            pq.setPaperId(copy.getId());
            pq.setQuestionId(item.getQuestionId());
            pq.setScore(item.getScore());
            pq.setSortOrder(item.getSortOrder());
            copies.add(pq);
        }
        if (!copies.isEmpty()) {
            paperQuestionService.saveBatch(copies);
        }
        return toVO(copy);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperVO updatePaper(PaperUpdateReq req) {
        Paper paper = getById(req.getId());
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }
        checkOwnPaper(paper);

        LocalDateTime startTime = req.getStartTime() == null ? paper.getStartTime() : req.getStartTime();
        LocalDateTime endTime = req.getEndTime() == null ? paper.getEndTime() : req.getEndTime();
        if (startTime != null && endTime != null && !startTime.isBefore(endTime)) {
            throw new BusinessException("开放时间必须早于截止时间");
        }
        if (req.getPaperName() != null) {
            paper.setPaperName(req.getPaperName());
        }
        if (req.getPaperType() != null) {
            paper.setPaperType(req.getPaperType());
        }
        paper.setStartTime(startTime);
        paper.setEndTime(endTime);
        paper.setLimitMinutes(req.getLimitMinutes());
        if (req.getAllowRetake() != null) {
            paper.setAllowRetake(req.getAllowRetake());
        }
        int maxAttempts = req.getMaxAttempts() == null ? 1 : req.getMaxAttempts();
        paper.setMaxAttempts(Integer.valueOf(0).equals(paper.getAllowRetake()) ? 1 : maxAttempts);
        if (req.getClassIds() != null) {
            List<Long> classIds = validateAndNormalizeClasses(req.getClassIds());
            paper.setClassId(classIds.get(0));
            savePaperClasses(paper.getId(), classIds);
        }
        updateById(paper);
        return toVO(paper);
    }

    @Override
    public Page<PaperVO> pageMyPapers(long pageNum, long pageSize) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
        LambdaQueryWrapper<Paper> wrapper = new LambdaQueryWrapper<Paper>()
                .eq(!isAdmin, Paper::getTeacherId, loginUser.getUserId())
                .orderByDesc(Paper::getCreateTime);
        Page<Paper> page = page(new Page<>(pageNum, pageSize), wrapper);

        Page<PaperVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    @Override
    public List<PaperVO> listStudentPapers() {
        Long studentId = SecurityUtil.getCurrentUserId();
        List<ClassStudent> classStudents = classStudentMapper.selectList(
                new LambdaQueryWrapper<ClassStudent>().eq(ClassStudent::getStudentId, studentId));
        if (classStudents.isEmpty()) {
            return List.of();
        }
        List<Long> classIds = classStudents.stream().map(ClassStudent::getClassId).distinct().toList();
        String idList = classIds.stream().map(String::valueOf).collect(Collectors.joining(","));

        List<Paper> papers = list(new LambdaQueryWrapper<Paper>()
                .eq(Paper::getStatus, 1)
                .eq(Paper::getSource, 0)
                .and(w -> w
                        .inSql(Paper::getId, "SELECT paper_id FROM paper_class WHERE class_id IN (" + idList + ")")
                        .or()
                        .in(Paper::getClassId, classIds))
                .orderByDesc(Paper::getCreateTime));
        return papers.stream().map(this::toVO).toList();
    }

    @Override
    public PaperDetailVO getPaperDetail(Long id) {
        Paper paper = getById(id);
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }

        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
        boolean isTeacher = loginUser.getRoles() != null && loginUser.getRoles().contains("TEACHER");
        boolean isStudent = loginUser.getRoles() != null && loginUser.getRoles().contains("STUDENT");

        if (isStudent) {
            // 学生只能查看本班已发布试卷
            if (!Integer.valueOf(1).equals(paper.getStatus())) {
                throw new BusinessException(Result.CODE_FORBIDDEN, "试卷未发布");
            }
            if (!isStudentInPaperClasses(loginUser.getUserId(), paper.getId())) {
                throw new BusinessException(Result.CODE_FORBIDDEN, "只能查看本班试卷");
            }
        } else if (isTeacher && !loginUser.getUserId().equals(paper.getTeacherId()) && !isAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能查看自己创建的试卷");
        }

        PaperDetailVO vo = new PaperDetailVO();
        BeanUtil.copyProperties(paper, vo);

        List<PaperQuestionVO> questions = paperQuestionMapper.selectQuestionsByPaperId(id);
        if (isStudent) {
            questions.forEach(q -> q.setStandardAnswer(null));
        }
        vo.setQuestions(questions);
        return vo;
    }

    /**
     * 校验当前登录教师（或管理员）是否为班级任课教师。
     */
    private void checkClassOwner(ClassInfo classInfo) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
        if (!loginUser.getUserId().equals(classInfo.getTeacherId()) && !isAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能为自己所带班级创建试卷");
        }
    }

    /**
     * 校验当前登录教师（或管理员）是否为试卷创建者。
     */
    private void checkOwnPaper(Paper paper) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
        if (!loginUser.getUserId().equals(paper.getTeacherId()) && !isAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能操作自己的试卷");
        }
    }

    private boolean isStudentInPaperClasses(Long studentId, Long paperId) {
        List<Long> classIds = listPaperClassIds(paperId);
        if (classIds.isEmpty()) {
            return false;
        }
        return classStudentMapper.selectCount(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getStudentId, studentId)
                .in(ClassStudent::getClassId, classIds)) > 0;
    }

    /**
     * 校验并去重发布班级，所有班级必须存在且属于当前教师（管理员不限）。
     */
    private List<Long> validateAndNormalizeClasses(List<Long> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            throw new BusinessException("请选择发布班级");
        }
        List<Long> ids = classIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            throw new BusinessException("请选择发布班级");
        }
        List<ClassInfo> classes = classInfoService.listByIds(ids);
        if (classes.size() != ids.size()) {
            throw new BusinessException("存在无效的班级，请刷新后重试");
        }
        for (ClassInfo classInfo : classes) {
            checkClassOwner(classInfo);
        }
        return ids;
    }

    /**
     * 重建试卷与班级的关联关系。
     */
    private void savePaperClasses(Long paperId, List<Long> classIds) {
        paperClassMapper.delete(new LambdaQueryWrapper<PaperClass>()
                .eq(PaperClass::getPaperId, paperId));
        for (Long classId : classIds) {
            PaperClass link = new PaperClass();
            link.setPaperId(paperId);
            link.setClassId(classId);
            paperClassMapper.insert(link);
        }
    }

    /**
     * 查询试卷关联的班级；历史数据没有关联记录时回退到 paper.class_id。
     */
    private List<Long> listPaperClassIds(Long paperId) {
        List<Long> classIds = paperClassMapper.selectList(new LambdaQueryWrapper<PaperClass>()
                        .eq(PaperClass::getPaperId, paperId))
                .stream().map(PaperClass::getClassId).distinct().toList();
        if (!classIds.isEmpty()) {
            return classIds;
        }
        Paper paper = getById(paperId);
        if (paper != null && paper.getClassId() != null && paper.getClassId() > 0) {
            return List.of(paper.getClassId());
        }
        return List.of();
    }

    /**
     * entity -> vo，避免直接返回 entity。
     */
    private PaperVO toVO(Paper paper) {
        PaperVO vo = new PaperVO();
        BeanUtil.copyProperties(paper, vo);
        List<Long> classIds = listPaperClassIds(paper.getId());
        vo.setClassIds(classIds);
        if (!classIds.isEmpty()) {
            vo.setClassNames(classInfoService.listByIds(classIds).stream()
                    .map(ClassInfo::getClassName).toList());
        } else {
            vo.setClassNames(List.of());
        }
        return vo;
    }
}
