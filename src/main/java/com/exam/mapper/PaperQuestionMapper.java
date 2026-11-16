package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.PaperQuestion;
import com.exam.vo.PaperQuestionVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 试卷-题目关联 Mapper。
 *
 * @author exam
 */
public interface PaperQuestionMapper extends BaseMapper<PaperQuestion> {

    /**
     * 查询试卷下的题目列表，JOIN question 获取题干、题型、选项、答案等信息。
     *
     * @param paperId 试卷 id
     * @return 试卷题目展示对象集合
     */
    @Select("SELECT pq.question_id AS questionId, pq.score, pq.sort_order AS sortOrder, " +
            "q.title, q.question_type AS questionType, q.options, q.standard_answer AS standardAnswer " +
            "FROM paper_question pq " +
            "LEFT JOIN question q ON pq.question_id = q.id " +
            "WHERE pq.paper_id = #{paperId} " +
            "ORDER BY pq.sort_order ASC")
    List<PaperQuestionVO> selectQuestionsByPaperId(@Param("paperId") Long paperId);
}
