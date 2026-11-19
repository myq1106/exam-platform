package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.QuestionFavorite;
import org.apache.ibatis.annotations.Mapper;

/**
 * 题目收藏 Mapper。
 *
 * @author exam
 */
@Mapper
public interface QuestionFavoriteMapper extends BaseMapper<QuestionFavorite> {
}
