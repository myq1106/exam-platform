package com.exam.cache;

import com.exam.vo.PaperStatisticsVO;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 默认的 No-Op 统计缓存实现：未开启 Redis 时使用。
 *
 * @author exam
 */
@Component
@ConditionalOnProperty(name = "exam.redis.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpStatisticsCache implements StatisticsCache {

    @Override
    public Optional<PaperStatisticsVO> get(Long paperId) {
        return Optional.empty();
    }

    @Override
    public void put(Long paperId, PaperStatisticsVO vo) {
        // no-op
    }

    @Override
    public void evict(Long paperId) {
        // no-op
    }
}
