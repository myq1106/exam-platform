package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.entity.KnowledgePoint;
import com.exam.entity.Question;
import com.exam.entity.QuestionFavorite;
import com.exam.exception.BusinessException;
import com.exam.mapper.QuestionFavoriteMapper;
import com.exam.service.FavoriteService;
import com.exam.service.KnowledgePointService;
import com.exam.service.QuestionService;
import com.exam.util.SecurityUtil;
import com.exam.vo.QuestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 题目收藏 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl extends ServiceImpl<QuestionFavoriteMapper, QuestionFavorite>
        implements FavoriteService {

    private final QuestionService questionService;
    private final KnowledgePointService knowledgePointService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggle(Long questionId) {
        Long studentId = SecurityUtil.getCurrentUserId();
        if (questionService.getById(questionId) == null) {
            throw new BusinessException("题目不存在");
        }
        QuestionFavorite existed = getOne(new LambdaQueryWrapper<QuestionFavorite>()
                .eq(QuestionFavorite::getStudentId, studentId)
                .eq(QuestionFavorite::getQuestionId, questionId));
        if (existed != null) {
            removeById(existed.getId());
            return false;
        }
        QuestionFavorite favorite = new QuestionFavorite();
        favorite.setStudentId(studentId);
        favorite.setQuestionId(questionId);
        save(favorite);
        return true;
    }

    @Override
    public boolean isFavorite(Long questionId) {
        Long studentId = SecurityUtil.getCurrentUserId();
        return count(new LambdaQueryWrapper<QuestionFavorite>()
                .eq(QuestionFavorite::getStudentId, studentId)
                .eq(QuestionFavorite::getQuestionId, questionId)) > 0;
    }

    @Override
    public List<QuestionVO> listMyFavorites() {
        Long studentId = SecurityUtil.getCurrentUserId();
        List<Long> questionIds = list(new LambdaQueryWrapper<QuestionFavorite>()
                .eq(QuestionFavorite::getStudentId, studentId)
                .orderByDesc(QuestionFavorite::getCreateTime))
                .stream().map(QuestionFavorite::getQuestionId).toList();
        if (questionIds.isEmpty()) {
            return List.of();
        }
        List<Question> questions = questionService.listByIds(questionIds);
        Map<Long, String> knowledgeNames = knowledgePointService.list().stream()
                .collect(Collectors.toMap(KnowledgePoint::getId, KnowledgePoint::getName, (a, b) -> a));
        return questions.stream().map(q -> {
            QuestionVO vo = new QuestionVO();
            BeanUtil.copyProperties(q, vo);
            vo.setKnowledgeName(q.getKnowledgeId() == null ? null : knowledgeNames.get(q.getKnowledgeId()));
            return vo;
        }).toList();
    }
}
