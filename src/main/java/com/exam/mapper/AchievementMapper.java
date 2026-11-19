package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.Achievement;
import org.apache.ibatis.annotations.Mapper;

/**
 * 成就定义 Mapper。
 *
 * @author exam
 */
@Mapper
public interface AchievementMapper extends BaseMapper<Achievement> {
}
