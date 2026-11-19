package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.CourseLesson;
import org.apache.ibatis.annotations.Mapper;

/**
 * 课程课时 Mapper。
 *
 * @author exam
 */
@Mapper
public interface CourseLessonMapper extends BaseMapper<CourseLesson> {
}
