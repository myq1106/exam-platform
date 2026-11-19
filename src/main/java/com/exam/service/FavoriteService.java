package com.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.entity.QuestionFavorite;
import com.exam.vo.QuestionVO;

import java.util.List;

/**
 * 题目收藏 Service（学生端）。
 *
 * @author exam
 */
public interface FavoriteService extends IService<QuestionFavorite> {

    /**
     * 切换收藏状态。
     *
     * @return true 已收藏，false 已取消
     */
    boolean toggle(Long questionId);

    /**
     * 当前题目是否已收藏。
     */
    boolean isFavorite(Long questionId);

    /**
     * 我的收藏题目列表。
     */
    List<QuestionVO> listMyFavorites();
}
