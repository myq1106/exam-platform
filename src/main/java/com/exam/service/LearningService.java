package com.exam.service;

import com.exam.dto.req.LearningProgressReq;
import com.exam.vo.CourseLearningDetailVO;
import com.exam.vo.CourseLearningVO;
import com.exam.vo.StudyDurationVO;

import java.util.List;

/**
 * 课程学习 Service：学习进度上报、学习课程列表、学习时长统计。
 *
 * @author exam
 */
public interface LearningService {

    /** 上报学习进度（学生）。 */
    void reportProgress(LearningProgressReq req);

    /** 我的课程学习进度列表（学生）。 */
    List<CourseLearningVO> myCourses();

    /** 课程学习详情（含课时列表与进度，学生）。 */
    CourseLearningDetailVO courseDetail(Long courseId);

    /** 学习时长统计（学生）。 */
    StudyDurationVO duration(int days);
}
