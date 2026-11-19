package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.LearningProgress;
import org.apache.ibatis.annotations.Mapper;

/**
 * 学习进度 Mapper。
 *
 * @author exam
 */
@Mapper
public interface LearningProgressMapper extends BaseMapper<LearningProgress> {
}
