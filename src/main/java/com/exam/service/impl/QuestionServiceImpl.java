package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.ai.AiRecommendClient;
import com.exam.ai.dto.AiGenerateQuestionsResp;
import com.exam.ai.dto.AiGeneratedQuestion;
import com.exam.dto.LoginUser;
import com.exam.dto.req.AiBatchGenerateReq;
import com.exam.dto.req.QuestionCreateReq;
import com.exam.dto.req.QuestionPageReq;
import com.exam.dto.req.QuestionUpdateReq;
import com.exam.entity.KnowledgePoint;
import com.exam.entity.PaperQuestion;
import com.exam.entity.Question;
import com.exam.exception.BusinessException;
import com.exam.excel.QuestionExcelService;
import com.exam.mapper.PaperQuestionMapper;
import com.exam.mapper.QuestionMapper;
import com.exam.service.KnowledgePointService;
import com.exam.service.QuestionService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.QuestionImportResultVO;
import com.exam.vo.QuestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 题目 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question> implements QuestionService {

    private final QuestionMapper questionMapper;
    private final KnowledgePointService knowledgePointService;
    private final QuestionExcelService questionExcelService;
    private final AiRecommendClient aiRecommendClient;
    private final PaperQuestionMapper paperQuestionMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionVO createQuestion(QuestionCreateReq req) {
        Question question = new Question();
        question.setTitle(req.getTitle());
        question.setQuestionType(req.getQuestionType());
        question.setDifficulty(req.getDifficulty());
        question.setKnowledgeId(req.getKnowledgeId());
        question.setOptions(toJsonString(req.getOptions()));
        question.setStandardAnswer(toJsonString(req.getStandardAnswer()));
        question.setScore(req.getScore());
        question.setReviewStatus(0);
        question.setCreatorId(SecurityUtil.getCurrentUserId());
        save(question);
        return toVO(question);
    }

    @Override
    public Page<QuestionVO> pageQuestions(QuestionPageReq req) {
        Page<QuestionVO> page = new Page<>(req.getPageNum(), req.getPageSize());
        questionMapper.selectQuestionPage(page, buildWrapper(req));
        return page;
    }

    /**
     * 构建题目查询条件。
     */
    private LambdaQueryWrapper<Question> buildWrapper(QuestionPageReq req) {
        return new LambdaQueryWrapper<Question>()
                .eq(req.getQuestionType() != null, Question::getQuestionType, req.getQuestionType())
                .eq(req.getDifficulty() != null, Question::getDifficulty, req.getDifficulty())
                .eq(req.getKnowledgeId() != null, Question::getKnowledgeId, req.getKnowledgeId())
                .eq(req.getReviewStatus() != null, Question::getReviewStatus, req.getReviewStatus())
                .like(StrUtil.isNotBlank(req.getKeyword()), Question::getTitle, req.getKeyword())
                .orderByDesc(Question::getCreateTime);
    }

    @Override
    public QuestionVO getQuestion(Long id) {
        Question question = getById(id);
        if (question == null) {
            throw new BusinessException("题目不存在");
        }
        return toVO(question);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionVO updateQuestion(QuestionUpdateReq req) {
        Question question = getById(req.getId());
        if (question == null) {
            throw new BusinessException("题目不存在");
        }
        checkOwnerOrAdmin(question);
        question.setTitle(req.getTitle());
        question.setQuestionType(req.getQuestionType());
        question.setDifficulty(req.getDifficulty());
        question.setKnowledgeId(req.getKnowledgeId());
        question.setOptions(toJsonString(req.getOptions()));
        question.setStandardAnswer(toJsonString(req.getStandardAnswer()));
        question.setScore(req.getScore());
        question.setReviewStatus(0);
        updateById(question);
        return toVO(question);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteQuestion(Long id) {
        Question question = getById(id);
        if (question == null) {
            throw new BusinessException("题目不存在");
        }
        checkOwnerOrAdmin(question);
        long refCount = paperQuestionMapper.selectCount(new LambdaQueryWrapper<PaperQuestion>()
                .eq(PaperQuestion::getQuestionId, id));
        if (refCount > 0) {
            throw new BusinessException("该题目已被 " + refCount + " 份试卷引用，无法删除");
        }
        // question 表无 deleted 字段，使用物理删除
        removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewQuestion(Long id, Integer reviewStatus) {
        Question question = getById(id);
        if (question == null) {
            throw new BusinessException("题目不存在");
        }
        // 仅管理员可审核
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
        if (!isAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "仅管理员可审核题目");
        }
        question.setReviewStatus(reviewStatus);
        updateById(question);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchReview(List<Long> ids, Integer reviewStatus) {
        checkAdmin();
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要审核的题目");
        }
        List<Question> questions = listByIds(ids);
        if (questions.isEmpty()) {
            throw new BusinessException("题目不存在");
        }
        questions.forEach(q -> q.setReviewStatus(reviewStatus));
        updateBatchById(questions);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionImportResultVO importQuestions(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要导入的 Excel 文件");
        }
        Long creatorId = SecurityUtil.getCurrentUserId();
        QuestionExcelService.ImportResult parsed = questionExcelService.parse(file);

        List<Question> questions = parsed.questions();
        questions.forEach(q -> {
            q.setReviewStatus(0);
            q.setCreatorId(creatorId);
        });
        if (!questions.isEmpty()) {
            saveBatch(questions);
        }

        QuestionImportResultVO result = new QuestionImportResultVO();
        result.setSuccessCount(questions.size());
        result.setFailCount(parsed.errors().size());
        result.setErrors(parsed.errors());
        return result;
    }

    @Override
    public byte[] exportQuestions(QuestionPageReq req) {
        List<Question> questions = list(buildWrapper(req));
        Map<Long, String> names = knowledgePointService.list().stream()
                .collect(Collectors.toMap(KnowledgePoint::getId, KnowledgePoint::getName, (a, b) -> a));
        return questionExcelService.export(questions, names);
    }

    @Override
    public byte[] buildImportTemplate() {
        return questionExcelService.buildTemplate();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int aiGenerateQuestions(AiBatchGenerateReq req) {
        Long teacherId = SecurityUtil.getCurrentUserId();
        List<String> failures = new ArrayList<>();
        int savedCount = 0;

        for (AiBatchGenerateReq.Item item : req.getItems()) {
            String knowledgeName = knowledgeName(item.getKnowledgeId());
            Optional<AiGenerateQuestionsResp> resp = aiRecommendClient.generateQuestions(
                    item.getQuestionType(), item.getCount(), item.getKnowledgeId(), knowledgeName, item.getDifficulty());
            if (resp.isEmpty() || resp.get().generated() == null || resp.get().generated().isEmpty()) {
                failures.add(typeName(item.getQuestionType()) + " " + item.getCount() + " 道");
                continue;
            }
            int current = 0;
            for (AiGeneratedQuestion generated : resp.get().generated()) {
                if (current >= item.getCount()) {
                    break;
                }
                if (generated == null || StrUtil.isBlank(generated.title())) {
                    continue;
                }
                Question question = toQuestion(generated, item, teacherId);
                save(question);
                current++;
                savedCount++;
            }
        }

        if (savedCount == 0) {
            throw new BusinessException("AI 未生成有效题目（" + String.join("、", failures)
                    + "）。请确认 ai-service 已启动并配置 DEEPSEEK_API_KEY");
        }
        return savedCount;
    }

    /**
     * AI 生成结果 -> 题目实体：题型/知识点以请求参数为准，避免模型输出漂移。
     */
    private Question toQuestion(AiGeneratedQuestion generated, AiBatchGenerateReq.Item item, Long creatorId) {
        int type = item.getQuestionType();
        Question question = new Question();
        question.setTitle(generated.title());
        question.setQuestionType(type);
        question.setDifficulty(generated.difficulty() == null ? defaultDifficulty(item.getDifficulty())
                : Math.min(5, Math.max(1, generated.difficulty())));
        question.setKnowledgeId(generated.knowledgeId() != null ? generated.knowledgeId() : item.getKnowledgeId());
        question.setOptions(generated.options());
        String answer = StrUtil.blankToDefault(generated.standardAnswer(), "");
        if (type == 3 && StrUtil.isNotBlank(generated.analysis())) {
            answer = answer + "\n\n【解析】" + generated.analysis();
        }
        question.setStandardAnswer(answer);
        BigDecimal score = generated.score();
        if (score == null || score.compareTo(BigDecimal.ZERO) <= 0) {
            score = switch (type) {
                case 1 -> BigDecimal.valueOf(5);
                case 2 -> BigDecimal.valueOf(10);
                default -> BigDecimal.valueOf(15);
            };
        }
        question.setScore(score);
        question.setReviewStatus(0);
        question.setCreatorId(creatorId);
        return question;
    }

    private Integer defaultDifficulty(Integer difficulty) {
        return difficulty == null ? 3 : difficulty;
    }

    private String knowledgeName(Long knowledgeId) {
        if (knowledgeId == null) {
            return null;
        }
        KnowledgePoint kp = knowledgePointService.getById(knowledgeId);
        return kp == null ? null : kp.getName();
    }

    private String typeName(Integer type) {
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

    private void checkAdmin() {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
        if (!isAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "仅管理员可执行该操作");
        }
    }

    /**
     * 校验当前登录用户是否为题目创建者或管理员。
     */
    private void checkOwnerOrAdmin(Question question) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
        if (!question.getCreatorId().equals(loginUser.getUserId()) && !isAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "仅创建者或管理员可操作该题目");
        }
    }

    /**
     * 将 options / standardAnswer 统一转为 JSON 字符串入库：
     * 字符串（单选答案、简答解析）原样入库；List/Map（多选答案、选项）序列化为 JSON。
     */
    private String toJsonString(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String str) {
            return str;
        }
        return JSONUtil.toJsonStr(value);
    }

    /**
     * entity -> vo，并补充知识点名称。
     */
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
