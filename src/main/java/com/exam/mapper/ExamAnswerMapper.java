package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.ExamAnswer;
import com.exam.vo.AnswerQuestionVO;
import com.exam.vo.KnowledgeMasteryVO;
import com.exam.vo.WrongQuestionVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 逐题作答明细 Mapper。
 *
 * @author exam
 */
public interface ExamAnswerMapper extends BaseMapper<ExamAnswer> {

    /**
     * 查询某条答题记录下的逐题明细，JOIN question 获取题干与选项。
     *
     * @param recordId 答题记录 id
     * @return 逐题作答展示对象集合
     */
    @Select("SELECT ea.id, ea.question_id AS questionId, ea.question_type AS questionType, " +
            "ea.answer, ea.standard_answer AS standardAnswer, ea.full_score AS fullScore, " +
            "ea.score, ea.is_correct AS isCorrect, ea.status, ea.comment, ea.sort_order AS sortOrder, " +
            "q.title, q.options " +
            "FROM exam_answer ea " +
            "LEFT JOIN question q ON ea.question_id = q.id " +
            "WHERE ea.record_id = #{recordId} " +
            "ORDER BY ea.sort_order ASC")
    List<AnswerQuestionVO> selectAnswersByRecordId(@Param("recordId") Long recordId);

    /**
     * 查询学生的错题本（做错的客观题，按题目聚合，展示最近一次错误作答与错误次数）。
     *
     * @param studentId 学生 id
     * @return 错题本展示对象集合
     */
    @Select("SELECT q.id AS questionId, q.title, q.question_type AS questionType, q.options, " +
            "q.standard_answer AS standardAnswer, q.difficulty, " +
            "k.id AS knowledgeId, k.name AS knowledgeName, " +
            "(SELECT ea2.answer FROM exam_answer ea2 " +
            "   JOIN exam_record er2 ON ea2.record_id = er2.id " +
            "   WHERE ea2.question_id = q.id AND er2.student_id = #{studentId} AND ea2.is_correct = 0 " +
            "   ORDER BY ea2.id DESC LIMIT 1) AS wrongAnswer, " +
            "COUNT(*) AS wrongCount, MAX(er.submit_time) AS lastWrongTime " +
            "FROM exam_answer ea " +
            "JOIN exam_record er ON ea.record_id = er.id " +
            "JOIN question q ON ea.question_id = q.id " +
            "LEFT JOIN knowledge_point k ON q.knowledge_id = k.id " +
            "WHERE er.student_id = #{studentId} AND ea.is_correct = 0 " +
            "GROUP BY q.id, q.title, q.question_type, q.options, q.standard_answer, q.difficulty, k.id, k.name " +
            "ORDER BY lastWrongTime DESC")
    List<WrongQuestionVO> selectWrongQuestionsByStudentId(@Param("studentId") Long studentId);

    /**
     * 查询学生的知识点掌握度（客观题正确率按知识点聚合）。
     *
     * @param studentId 学生 id
     * @return 知识点掌握度集合（masteryRate 由 Service 计算）
     */
    @Select("SELECT k.id AS knowledgeId, k.name AS knowledgeName, " +
            "COUNT(*) AS totalCount, " +
            "SUM(CASE WHEN ea.is_correct = 1 THEN 1 ELSE 0 END) AS correctCount " +
            "FROM exam_answer ea " +
            "JOIN exam_record er ON ea.record_id = er.id " +
            "JOIN question q ON ea.question_id = q.id " +
            "LEFT JOIN knowledge_point k ON q.knowledge_id = k.id " +
            "WHERE er.student_id = #{studentId} AND ea.is_correct IS NOT NULL AND q.knowledge_id IS NOT NULL " +
            "GROUP BY k.id, k.name")
    List<KnowledgeMasteryVO> selectKnowledgeMasteryByStudentId(@Param("studentId") Long studentId);
}
