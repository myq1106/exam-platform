package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.dto.RankRow;
import com.exam.entity.PointsLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 积分流水 Mapper。
 *
 * @author exam
 */
@Mapper
public interface PointsLogMapper extends BaseMapper<PointsLog> {

    /**
     * 按时间段聚合正向积分排行（周榜 / 月榜）。
     *
     * @param start 起始时间（含）
     * @param end   结束时间（不含）
     * @param limit 返回条数
     */
    @Select("SELECT user_id AS userId, CAST(SUM(points) AS SIGNED) AS points " +
            "FROM points_log " +
            "WHERE points > 0 AND create_time >= #{start} AND create_time < #{end} " +
            "GROUP BY user_id " +
            "ORDER BY points DESC " +
            "LIMIT #{limit}")
    List<RankRow> rankByPoints(@Param("start") LocalDateTime start,
                               @Param("end") LocalDateTime end,
                               @Param("limit") int limit);
}
