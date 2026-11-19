package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.DiscussionReply;
import org.apache.ibatis.annotations.Mapper;

/**
 * 答疑回复 Mapper。
 *
 * @author exam
 */
@Mapper
public interface DiscussionReplyMapper extends BaseMapper<DiscussionReply> {
}
