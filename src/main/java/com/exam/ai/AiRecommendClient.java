package com.exam.ai;

import cn.hutool.core.util.StrUtil;
import com.exam.ai.dto.AiChatDto;
import com.exam.ai.dto.AiGeneratePaperResp;
import com.exam.ai.dto.AiGenerateQuestionsReq;
import com.exam.ai.dto.AiGenerateQuestionsResp;
import com.exam.ai.dto.AiLearningReportReq;
import com.exam.ai.dto.AiLearningReportResp;
import com.exam.ai.dto.AiPaperRequest;
import com.exam.ai.dto.AiQuestion;
import com.exam.ai.dto.AiRecommendRequest;
import com.exam.ai.dto.AiRecommendResp;
import com.exam.ai.dto.AiSubjectiveGradeItem;
import com.exam.ai.dto.AiSubjectiveGradeReq;
import com.exam.ai.dto.AiSubjectiveGradeResp;
import com.exam.config.AiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

/**
 * AI 服务 HTTP 客户端：调用 {@code ai-service} 的个性化推荐与智能组卷接口。
 *
 * <p>设计为「尽力而为」：未启用或调用失败时返回 {@link Optional#empty()}，
 * 由调用方降级为本地算法，保证 AI 服务不可用不影响主流程。</p>
 *
 * @author exam
 */
@Slf4j
@Component
public class AiRecommendClient {

    private final AiProperties properties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public AiRecommendClient(AiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getConnectTimeout());
        factory.setReadTimeout(properties.getReadTimeout());
        RestClient.Builder builder = RestClient.builder().requestFactory(factory);
        if (StrUtil.isNotBlank(properties.getBaseUrl())) {
            builder.baseUrl(properties.getBaseUrl());
        }
        this.restClient = builder.build();
    }

    /** 截断响应体，便于日志定位非 JSON 响应（如误打到 HTML 页面）。 */
    private static String preview(String body) {
        if (body == null) {
            return "(空响应体)";
        }
        return body.length() > 300 ? body.substring(0, 300) + "..." : body;
    }

    /**
     * 调用 AI 服务个性化推荐，返回选中题目 id 与生成的新题目。
     *
     * @param questions        候选题目（已审核的客观题）
     * @param weakKnowledgeIds 薄弱知识点 id 集合
     * @param count            推荐数量
     * @return 推荐结果；未启用或失败时返回 {@link Optional#empty()}
     */
    public Optional<AiRecommendResp> recommend(List<AiQuestion> questions, List<Long> weakKnowledgeIds, int count) {
        if (!properties.isEnabled()) {
            return Optional.empty();
        }
        String raw = null;
        try {
            AiRecommendRequest req = new AiRecommendRequest(questions, weakKnowledgeIds, count);
            raw = restClient.post()
                    .uri("/recommend")
                    .body(req)
                    .retrieve()
                    .body(String.class);
            AiRecommendResp resp = objectMapper.readValue(raw, AiRecommendResp.class);
            return Optional.ofNullable(resp);
        } catch (Exception e) {
            String body = raw != null ? raw : (e instanceof RestClientResponseException rce ? rce.getResponseBodyAsString() : null);
            log.warn("AI 推荐服务调用失败，降级为本地推荐：{}；响应内容：{}", e.getMessage(), preview(body));
            return Optional.empty();
        }
    }

    /**
     * 调用 AI 服务智能组卷，返回组卷方案与生成的新题目。
     *
     * @param questions       候选题目（已审核，已按知识点/难度过滤）
     * @param singleCount     单选题数量
     * @param multipleCount   多选题数量
     * @param subjectiveCount 简答题数量
     * @return 组卷结果；未启用或失败时返回 {@link Optional#empty()}
     */
    public Optional<AiGeneratePaperResp> generatePaper(List<AiQuestion> questions,
                                                       int singleCount, int multipleCount, int subjectiveCount) {
        if (!properties.isEnabled()) {
            return Optional.empty();
        }
        String raw = null;
        try {
            AiPaperRequest req = new AiPaperRequest(questions, singleCount, multipleCount, subjectiveCount);
            raw = restClient.post()
                    .uri("/generate-paper")
                    .body(req)
                    .retrieve()
                    .body(String.class);
            AiGeneratePaperResp resp = objectMapper.readValue(raw, AiGeneratePaperResp.class);
            return Optional.ofNullable(resp);
        } catch (Exception e) {
            String body = raw != null ? raw : (e instanceof RestClientResponseException rce ? rce.getResponseBodyAsString() : null);
            log.warn("AI 组卷服务调用失败，降级为本地组卷：{}；响应内容：{}", e.getMessage(), preview(body));
            return Optional.empty();
        }
    }

    /**
     * 调用 AI 服务生成新题目，用于题库题目不足时补足缺口。
     *
     * @param questionType  题型：1 单选 2 多选 3 简答
     * @param count         需要生成的题目数量
     * @param knowledgeId   知识点 id（可为空）
     * @param knowledgeName 知识点名称（可为空）
     * @param difficulty    难度 1~5（可为空）
     * @return 生成结果；未启用、AI 未配置大模型或调用失败时返回 {@link Optional#empty()}
     */
    public Optional<AiGenerateQuestionsResp> generateQuestions(Integer questionType, int count,
                                                               Long knowledgeId, String knowledgeName,
                                                               Integer difficulty) {
        if (!properties.isEnabled()) {
            return Optional.empty();
        }
        String raw = null;
        try {
            AiGenerateQuestionsReq req = new AiGenerateQuestionsReq(
                    questionType, count, knowledgeId, knowledgeName, difficulty);
            raw = restClient.post()
                    .uri("/generate-questions")
                    .body(req)
                    .retrieve()
                    .body(String.class);
            AiGenerateQuestionsResp resp = objectMapper.readValue(raw, AiGenerateQuestionsResp.class);
            return Optional.ofNullable(resp);
        } catch (Exception e) {
            String body = raw != null ? raw : (e instanceof RestClientResponseException rce ? rce.getResponseBodyAsString() : null);
            log.warn("AI 生成题目失败（题型 {}，数量 {}）：{}；响应内容：{}",
                    questionType, count, e.getMessage(), preview(body));
            return Optional.empty();
        }
    }

    /**
     * 调用 AI 服务对主观题作答批量智能评分，返回建议得分与评语（与请求顺序一致）。
     *
     * @param items 待评分的主观题列表（题干 / 参考答案 / 学生作答 / 满分）
     * @return 评分结果；未启用、AI 未配置大模型或调用失败时返回 {@link Optional#empty()}
     */
    public Optional<AiSubjectiveGradeResp> gradeSubjective(List<AiSubjectiveGradeItem> items) {
        if (!properties.isEnabled() || items == null || items.isEmpty()) {
            return Optional.empty();
        }
        String raw = null;
        try {
            AiSubjectiveGradeReq req = new AiSubjectiveGradeReq(items);
            raw = restClient.post()
                    .uri("/grade-subjective")
                    .body(req)
                    .retrieve()
                    .body(String.class);
            AiSubjectiveGradeResp resp = objectMapper.readValue(raw, AiSubjectiveGradeResp.class);
            return Optional.ofNullable(resp);
        } catch (Exception e) {
            String body = raw != null ? raw : (e instanceof RestClientResponseException rce ? rce.getResponseBodyAsString() : null);
            log.warn("AI 主观题评分失败：{}；响应内容：{}", e.getMessage(), preview(body));
            return Optional.empty();
        }
    }

    /**
     * 调用 AI 服务生成学情诊断报告。
     *
     * @param req 学情数据（平均分 / 及格率 / 作答次数 / 知识点掌握度）
     * @return 诊断报告；未启用、AI 未配置大模型或调用失败时返回 {@link Optional#empty()}
     */
    public Optional<AiLearningReportResp> learningReport(AiLearningReportReq req) {
        if (!properties.isEnabled() || req == null) {
            return Optional.empty();
        }
        String raw = null;
        try {
            raw = restClient.post()
                    .uri("/learning-report")
                    .body(req)
                    .retrieve()
                    .body(String.class);
            AiLearningReportResp resp = objectMapper.readValue(raw, AiLearningReportResp.class);
            return Optional.ofNullable(resp);
        } catch (Exception e) {
            String body = raw != null ? raw : (e instanceof RestClientResponseException rce ? rce.getResponseBodyAsString() : null);
            log.warn("AI 学情报告生成失败：{}；响应内容：{}", e.getMessage(), preview(body));
            return Optional.empty();
        }
    }

    /**
     * 调用 AI 助手进行多轮对话。
     *
     * @param req 已校验并注入用户角色的对话请求
     * @return 文本回答；未启用或调用失败时返回 {@link Optional#empty()}
     */
    public Optional<AiChatDto.Response> chat(AiChatDto.Request req) {
        if (!properties.isEnabled() || req == null) {
            return Optional.empty();
        }
        String raw = null;
        try {
            raw = restClient.post()
                    .uri("/chat")
                    .body(req)
                    .retrieve()
                    .body(String.class);
            AiChatDto.Response resp = objectMapper.readValue(raw, AiChatDto.Response.class);
            return Optional.ofNullable(resp);
        } catch (Exception e) {
            String body = raw != null ? raw : (e instanceof RestClientResponseException rce ? rce.getResponseBodyAsString() : null);
            log.warn("AI 助手对话失败：{}；响应内容：{}", e.getMessage(), preview(body));
            return Optional.empty();
        }
    }
}
