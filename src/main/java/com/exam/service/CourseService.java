package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.req.CourseSaveReq;
import com.exam.entity.Course;
import com.exam.vo.CourseVO;

import java.util.List;

/**
 * 课程 Service。
 *
 * @author exam
 */
public interface CourseService extends IService<Course> {

    /**
     * 分页查询课程：管理员看全部，教师看自己创建的，学生只看已发布课程。
     */
    Page<CourseVO> pageCourses(String keyword, long pageNum, long pageSize);

    /**
     * 课程下拉选项（按角色过滤）。
     */
    List<CourseVO> listOptions();

    /**
     * 课程详情（含章节列表）。
     */
    CourseVO getCourseDetail(Long id);

    /**
     * 新增 / 修改课程。
     */
    CourseVO saveCourse(CourseSaveReq req);

    /**
     * 删除课程（存在章节时不允许删除）。
     */
    void deleteCourse(Long id);
}
