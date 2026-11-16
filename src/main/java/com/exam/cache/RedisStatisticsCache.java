package com.exam.cache;

import com.exam.vo.PaperStatisticsVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * Redis 统计缓存实现：开启 {@code exam.redis.enabled=true} 后生效。
 *
 * <p>缓存 TTL 5 分钟，统计结果允许短暂延迟（最终一致）。</p>
 *
 * @author exam
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "exam.redis.enabled", havingValue = "true")
@RequiredArgsConstructor
public class RedisStatisticsCache implements StatisticsCache {

    private static final Duration TTL = Duration.ofMinutes(5);
    private static final String KEY_PREFIX = "exam:statistics:paper:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public Optional<PaperStatisticsVO> get(Long paperId) {
        try {
            String json = stringRedisTemplate.opsForValue().get(key(paperId));
            if (json == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(objectMapper.readValue(json, PaperStatisticsVO.class));
        } catch (Exception e) {
            log.warn("读取统计缓存失败 paperId={}", paperId, e);
            return Optional.empty();
        }
    }

    @Override
    public void put(Long paperId, PaperStatisticsVO vo) {
        try {
            stringRedisTemplate.opsForValue().set(key(paperId), objectMapper.writeValueAsString(vo), TTL);
        } catch (Exception e) {
            log.warn("写入统计缓存失败 paperId={}", paperId, e);
        }
    }

    @Override
    public void evict(Long paperId) {
        try {
            stringRedisTemplate.delete(key(paperId));
        } catch (Exception e) {
            log.warn("删除统计缓存失败 paperId={}", paperId, e);
        }
    }

    private String key(Long paperId) {
        return KEY_PREFIX + paperId;
    }
}
