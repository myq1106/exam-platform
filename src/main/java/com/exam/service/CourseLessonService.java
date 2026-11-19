package com.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.req.CourseLessonSaveReq;
import com.exam.entity.CourseLesson;
import com.exam.vo.CourseLessonVO;

import java.util.List;

/**
 * 课程课时 Service：教师维护课程学习内容，学生查看（含进度）。
 *
 * @author exam
 */
public interface CourseLessonService extends IService<CourseLesson> {

    /** 按课程列出课时（教师看全部，学生看已发布并附带进度）。 */
    List<CourseLessonVO> listByCourse(Long courseId);

    /** 课时详情。 */
    CourseLessonVO getDetail(Long id);

    /** 新增 / 修改课时。 */
    CourseLessonVO save(CourseLessonSaveReq req);

    /** 删除课时。 */
    void delete(Long id);
}
