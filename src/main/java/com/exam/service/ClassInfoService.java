package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.req.ClassCreateReq;
import com.exam.dto.req.ClassJoinReq;
import com.exam.dto.req.ClassUpdateReq;
import com.exam.entity.ClassInfo;
import com.exam.vo.ClassStudentVO;
import com.exam.vo.ClassVO;

import java.util.List;

/**
 * 班级信息 Service。
 *
 * @author exam
 */
public interface ClassInfoService extends IService<ClassInfo> {

    /**
     * 教师创建班级，返回班级展示对象。
     */
    ClassVO createClass(ClassCreateReq req);

    /**
     * 教师分页查询自己创建的班级。
     */
    Page<ClassVO> pageMyClasses(long pageNum, long pageSize);

    /**
     * 查询班级下的学生列表（JOIN sys_user）。
     */
    List<ClassStudentVO> listStudents(Long classId);

    /**
     * 学生通过邀请码加入班级。
     */
    void joinClass(ClassJoinReq req);

    /**
     * 修改班级信息（名称 / 描述 / 归档状态）。
     */
    ClassVO updateClass(ClassUpdateReq req);

    /**
     * 按学生账号将学生加入班级。
     */
    void addStudent(Long classId, String username);

    /**
     * 将学生移出班级。
     */
    void removeStudent(Long classId, Long studentId);

    /**
     * 学生查看自己已加入的班级。
     */
    List<ClassVO> listMyClasses();

    /**
     * 学生主动退出班级。
     */
    void leaveClass(Long classId);

    /**
     * 教师重置班级邀请码（班级号）。
     */
    ClassVO resetInviteCode(Long classId);

    /**
     * 删除班级（需先清空学生、课程与试卷关联）。
     */
    void deleteClass(Long classId);
}
