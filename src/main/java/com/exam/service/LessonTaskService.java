package com.exam.service;

import com.exam.dto.req.LessonTaskSaveReq;
import com.exam.vo.LessonTaskVO;

import java.util.List;

/**
 * 课时学习任务 Service。
 *
 * @author exam
 */
public interface LessonTaskService {

    /**
     * 按课程查询学习任务（学生视角附带自己的学习进度）。
     */
    List<LessonTaskVO> listByCourse(Long courseId);

    /**
     * 新增 / 修改学习任务（教师只能操作自己的课程）。
     */
    LessonTaskVO save(LessonTaskSaveReq req);

    /**
     * 删除学习任务。
     */
    void delete(Long id);
}
