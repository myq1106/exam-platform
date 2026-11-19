package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.Course;
import org.apache.ibatis.annotations.Mapper;

/**
 * 课程 Mapper。
 *
 * @author exam
 */
@Mapper
public interface CourseMapper extends BaseMapper<Course> {
}
