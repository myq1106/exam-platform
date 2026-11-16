package com.exam.ai;

import cn.hutool.core.util.StrUtil;
import com.exam.ai.dto.AiQuestion;
import com.exam.ai.dto.AiRecommendRequest;
import com.exam.config.AiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/**
 * AI 推荐服务 HTTP 客户端：调用 {@code ai-service} 的 {@code POST /recommend} 接口。
 *
 * <p>设计为「尽力而为」：未启用或调用失败时返回 {@link Optional#empty()}，
 * 由调用方降级为本地抽题，保证 AI 服务不可用不影响主流程。</p>
 *
 * @author exam
 */
@Slf4j
@Component
public class AiRecommendClient {

    private final AiProperties properties;
    private final RestClient restClient;

    public AiRecommendClient(AiProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getConnectTimeout());
        factory.setReadTimeout(properties.getReadTimeout());
        RestClient.Builder builder = RestClient.builder().requestFactory(factory);
        if (StrUtil.isNotBlank(properties.getBaseUrl())) {
            builder.baseUrl(properties.getBaseUrl());
        }
        this.restClient = builder.build();
    }

    /**
     * 调用 AI 服务推荐客观题，返回按推荐优先级排序的题目 id 列表。
     *
     * @param questions        候选题目（已审核的客观题）
     * @param weakKnowledgeIds 薄弱知识点 id 集合
     * @param count            推荐数量
     * @return 推荐题目 id 列表；未启用或失败时返回 {@link Optional#empty()}
     */
    public Optional<List<Long>> recommend(List<AiQuestion> questions, List<Long> weakKnowledgeIds, int count) {
        if (!properties.isEnabled()) {
            return Optional.empty();
        }
        try {
            AiRecommendRequest req = new AiRecommendRequest(questions, weakKnowledgeIds, count);
            List<Integer> ids = restClient.post()
                    .uri("/recommend")
                    .body(req)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Integer>>() {
                    });
            if (ids == null) {
                return Optional.empty();
            }
            return Optional.of(ids.stream().map(Integer::longValue).toList());
        } catch (Exception e) {
            log.warn("AI 推荐服务调用失败，降级为本地推荐：{}", e.getMessage());
            return Optional.empty();
        }
    }
}
