package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.Discussion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 答疑主题 Mapper。
 *
 * @author exam
 */
@Mapper
public interface DiscussionMapper extends BaseMapper<Discussion> {
}
