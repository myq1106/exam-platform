package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.StudyDurationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 学习时长流水 Mapper。
 *
 * @author exam
 */
@Mapper
public interface StudyDurationLogMapper extends BaseMapper<StudyDurationLog> {
}
