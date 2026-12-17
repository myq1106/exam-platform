package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.ExamRecord;
import com.exam.vo.AnswerRecordVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 答题记录 Mapper。
 *
 * @author exam
 */
public interface ExamRecordMapper extends BaseMapper<ExamRecord> {

    /**
     * 查询某试卷下的全部答题记录，JOIN 试卷与学生获取名称信息。
     *
     * @param paperId 试卷 id
     * @return 答题记录展示对象集合
     */
    @Select("SELECT er.id, er.paper_id AS paperId, p.paper_name AS paperName, " +
            "er.student_id AS studentId, u.real_name AS studentName, u.username AS studentUsername, " +
            "er.total_score AS totalScore, er.objective_score AS objectiveScore, " +
            "er.subjective_score AS subjectiveScore, er.status, " +
            "er.submit_time AS submitTime, er.graded_time AS gradedTime, " +
            "er.switch_count AS switchCount, er.auto_submit AS autoSubmit " +
            "FROM exam_record er " +
            "LEFT JOIN paper p ON er.paper_id = p.id " +
            "LEFT JOIN sys_user u ON er.student_id = u.id " +
            "WHERE er.paper_id = #{paperId} " +
            "ORDER BY er.submit_time DESC")
    List<AnswerRecordVO> selectRecordsByPaperId(@Param("paperId") Long paperId);
}
