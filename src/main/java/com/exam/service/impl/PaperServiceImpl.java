package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.LoginUser;
import com.exam.dto.req.AutoPaperReq;
import com.exam.dto.req.PaperCreateReq;
import com.exam.entity.ClassInfo;
import com.exam.entity.ClassStudent;
import com.exam.entity.Paper;
import com.exam.entity.PaperQuestion;
import com.exam.entity.Question;
import com.exam.exception.BusinessException;
import com.exam.mapper.ClassStudentMapper;
import com.exam.mapper.PaperMapper;
import com.exam.mapper.PaperQuestionMapper;
import com.exam.service.ClassInfoService;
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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private final QuestionService questionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperVO createPaper(PaperCreateReq req) {
        Long teacherId = SecurityUtil.getCurrentUserId();

        ClassInfo classInfo = classInfoService.getById(req.getClassId());
        if (classInfo == null) {
            throw new BusinessException("班级不存在");
        }
        checkClassOwner(classInfo);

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
        paper.setClassId(req.getClassId());
        paper.setPaperType(req.getPaperType());
        paper.setStartTime(req.getStartTime());
        paper.setEndTime(req.getEndTime());
        paper.setLimitMinutes(req.getLimitMinutes());
        paper.setAllowRetake(req.getAllowRetake());
        paper.setTotalScore(totalScore);
        paper.setStatus(0);
        paper.setDeleted(0);
        save(paper);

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
        ClassInfo classInfo = classInfoService.getById(req.getClassId());
        if (classInfo == null) {
            throw new BusinessException("班级不存在");
        }
        checkClassOwner(classInfo);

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

        List<Question> selected = PaperAutoSelector.select(pool, typeCounts, new SecureRandom());

        BigDecimal totalScore = selected.stream()
                .map(Question::getScore)
                .map(score -> score == null ? BigDecimal.ZERO : score)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Paper paper = new Paper();
        paper.setPaperName(req.getPaperName());
        paper.setTeacherId(teacherId);
        paper.setClassId(req.getClassId());
        paper.setPaperType(req.getPaperType());
        paper.setStartTime(req.getStartTime());
        paper.setEndTime(req.getEndTime());
        paper.setLimitMinutes(req.getLimitMinutes());
        paper.setAllowRetake(req.getAllowRetake());
        paper.setTotalScore(totalScore);
        paper.setStatus(0);
        paper.setDeleted(0);
        save(paper);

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
    public Page<PaperVO> pageMyPapers(long pageNum, long pageSize) {
        Long teacherId = SecurityUtil.getCurrentUserId();
        LambdaQueryWrapper<Paper> wrapper = new LambdaQueryWrapper<Paper>()
                .eq(Paper::getTeacherId, teacherId)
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

        List<Paper> papers = list(new LambdaQueryWrapper<Paper>()
                .in(Paper::getClassId, classIds)
                .eq(Paper::getStatus, 1)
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
            if (!isStudentInClass(loginUser.getUserId(), paper.getClassId())) {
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

    private boolean isStudentInClass(Long studentId, Long classId) {
        return classStudentMapper.selectCount(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, classId)
                .eq(ClassStudent::getStudentId, studentId)) > 0;
    }

    /**
     * entity -> vo，避免直接返回 entity。
     */
    private PaperVO toVO(Paper paper) {
        PaperVO vo = new PaperVO();
        BeanUtil.copyProperties(paper, vo);
        return vo;
    }
}
