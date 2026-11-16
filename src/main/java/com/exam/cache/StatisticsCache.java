package com.exam.cache;

import com.exam.vo.PaperStatisticsVO;

import java.util.Optional;

/**
 * 学情统计缓存抽象：默认 No-Op，开启 Redis 后由 {@code RedisStatisticsCache} 实现。
 *
 * @author exam
 */
public interface StatisticsCache {

    /**
     * 读取试卷统计缓存。
     */
    Optional<PaperStatisticsVO> get(Long paperId);

    /**
     * 写入试卷统计缓存。
     */
    void put(Long paperId, PaperStatisticsVO vo);

    /**
     * 失效指定试卷统计缓存。
     */
    void evict(Long paperId);
}
