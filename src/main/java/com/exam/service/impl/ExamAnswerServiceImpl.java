package com.exam.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.entity.ExamAnswer;
import com.exam.mapper.ExamAnswerMapper;
import com.exam.service.ExamAnswerService;
import org.springframework.stereotype.Service;

/**
 * 逐题作答明细 Service 实现。
 *
 * @author exam
 */
@Service
public class ExamAnswerServiceImpl extends ServiceImpl<ExamAnswerMapper, ExamAnswer> implements ExamAnswerService {
}
