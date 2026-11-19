package com.exam.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 推荐服务配置：对接独立的 {@code ai-service}（FastAPI）。
 *
 * <p>默认关闭；开启后调用 ai-service 的个性化推荐接口，
 * 服务不可用或未开启时自动降级为本地抽题（最终一致，不影响主流程）。</p>
 *
 * @author exam
 */
@Data
@Component
@ConfigurationProperties(prefix = "exam.ai")
public class AiProperties {

    /** 是否启用 AI 推荐服务 */
    private boolean enabled = false;

    /** ai-service 基础地址 */
    private String baseUrl = "http://localhost:8001";

    /** 连接超时（毫秒） */
    private int connectTimeout = 2000;

    /** 读取超时（毫秒）。大模型生成耗时较长，默认 60s */
    private int readTimeout = 60000;
}
