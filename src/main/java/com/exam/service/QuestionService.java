package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.req.AiBatchGenerateReq;
import com.exam.dto.req.QuestionCreateReq;
import com.exam.dto.req.QuestionPageReq;
import com.exam.dto.req.QuestionUpdateReq;
import com.exam.entity.Question;
import com.exam.vo.QuestionImportResultVO;
import com.exam.vo.QuestionVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
/**
 * 题目 Service。
 *
 * @author exam
 */
public interface QuestionService extends IService<Question> {

    /**
     * 教师创建题目，返回题目展示对象。
     */
    QuestionVO createQuestion(QuestionCreateReq req);

    /**
     * 分页查询题目（动态条件 + 关联知识点名称）。
     */
    Page<QuestionVO> pageQuestions(QuestionPageReq req);

    /**
     * 查询题目详情。
     */
    QuestionVO getQuestion(Long id);

    /**
     * 修改题目（仅创建者或管理员），修改后重置为待审核。
     */
    QuestionVO updateQuestion(QuestionUpdateReq req);

    /**
     * 删除题目（仅创建者或管理员）。
     */
    void deleteQuestion(Long id);

    /**
     * 审核题目（仅管理员），通过/驳回。
     */
    void reviewQuestion(Long id, Integer reviewStatus);

    /**
     * 批量审核题目（仅管理员）。
     */
    void batchReview(List<Long> ids, Integer reviewStatus);

    /**
     * 从 Excel 批量导入题目（导入后为待审核）。
     */
    QuestionImportResultVO importQuestions(MultipartFile file);

    /**
     * 按查询条件导出题目为 Excel。
     */
    byte[] exportQuestions(QuestionPageReq req);

    /**
     * 生成题库导入模板。
     */
    byte[] buildImportTemplate();

    /**
     * 调用 AI 批量生成题目并落库（待审核），返回生成成功数量。
     */
    int aiGenerateQuestions(AiBatchGenerateReq req);
}
