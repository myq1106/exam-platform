package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.Homework;
import org.apache.ibatis.annotations.Mapper;

/**
 * 作业 Mapper。
 *
 * @author exam
 */
@Mapper
public interface HomeworkMapper extends BaseMapper<Homework> {
}
