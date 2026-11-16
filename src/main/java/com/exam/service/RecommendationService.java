package com.exam.service;

import com.exam.vo.QuestionVO;

import java.util.List;

/**
 * 个性化习题推荐 Service：根据学生薄弱知识点推荐客观题。
 *
 * @author exam
 */
public interface RecommendationService {

    /**
     * 为当前登录学生推荐客观题。
     *
     * @param count 推荐数量（1~50）
     * @return 按推荐优先级排序的题目列表
     */
    List<QuestionVO> recommendQuestions(int count);
}
