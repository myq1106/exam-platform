package com.exam.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.entity.PaperQuestion;
import com.exam.mapper.PaperQuestionMapper;
import com.exam.service.PaperQuestionService;
import org.springframework.stereotype.Service;

/**
 * 试卷-题目关联 Service 实现。
 *
 * @author exam
 */
@Service
public class PaperQuestionServiceImpl extends ServiceImpl<PaperQuestionMapper, PaperQuestion> implements PaperQuestionService {
}
