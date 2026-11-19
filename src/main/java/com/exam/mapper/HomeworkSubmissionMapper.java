package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.HomeworkSubmission;
import com.exam.vo.HomeworkSubmissionVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 作业提交 Mapper。
 *
 * @author exam
 */
@Mapper
public interface HomeworkSubmissionMapper extends BaseMapper<HomeworkSubmission> {

    /**
     * 查询某次作业的提交列表（JOIN sys_user 获取学生账号与姓名）。
     *
     * @param homeworkId 作业 id
     * @return 提交展示对象集合
     */
    @Select("SELECT hs.id, hs.homework_id AS homeworkId, hs.student_id AS studentId, " +
            "u.username, u.real_name AS realName, hs.content, hs.attachment_url AS attachmentUrl, " +
            "hs.score, hs.comment, hs.status, hs.submit_time AS submitTime, hs.grade_time AS gradeTime " +
            "FROM homework_submission hs LEFT JOIN sys_user u ON hs.student_id = u.id " +
            "WHERE hs.homework_id = #{homeworkId} " +
            "ORDER BY hs.status ASC, hs.submit_time ASC")
    List<HomeworkSubmissionVO> selectVOsByHomeworkId(@Param("homeworkId") Long homeworkId);
}
