package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.req.AnswerSubmitReq;
import com.exam.dto.req.GradeReq;
import com.exam.entity.ExamRecord;
import com.exam.vo.AnswerDetailVO;
import com.exam.vo.AnswerRecordVO;
import com.exam.vo.WrongQuestionVO;

import java.util.List;

/**
 * 答题记录 Service。
 *
 * @author exam
 */
public interface ExamRecordService extends IService<ExamRecord> {

    /**
     * 学生交卷：客观题自动判分，主观题置为待批阅，返回答题记录展示对象。
     */
    AnswerRecordVO submitPaper(AnswerSubmitReq req);

    /**
     * 学生分页查询自己的答题记录。
     */
    Page<AnswerRecordVO> pageMyRecords(long pageNum, long pageSize);

    /**
     * 学生查看自己的答题记录详情（未批阅主观题参考答案脱敏）。
     */
    AnswerDetailVO getMyRecordDetail(Long recordId);

    /**
     * 教师查看某试卷下的全部答题记录（待批阅列表）。
     */
    List<AnswerRecordVO> listPaperRecords(Long paperId);

    /**
     * 教师查看答题记录详情（含参考答案，用于批阅）。
     */
    AnswerDetailVO getRecordDetailForGrade(Long recordId);

    /**
     * 教师批阅主观题，重算总分并流转状态。
     */
    void gradeSubjective(Long recordId, GradeReq req);

    /**
     * 学生查看自己的错题本（做错的客观题，按题目聚合）。
     */
    List<WrongQuestionVO> listWrongQuestions();
}
