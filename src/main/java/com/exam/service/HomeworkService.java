package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.req.HomeworkGradeReq;
import com.exam.dto.req.HomeworkSaveReq;
import com.exam.dto.req.HomeworkSubmitReq;
import com.exam.entity.Homework;
import com.exam.vo.HomeworkSubmissionVO;
import com.exam.vo.HomeworkVO;

import java.util.List;

/**
 * 作业 Service。
 *
 * @author exam
 */
public interface HomeworkService extends IService<Homework> {

    /**
     * 分页查询作业：管理员看全部，教师看自己发布的，学生看本班已发布作业。
     */
    Page<HomeworkVO> pageHomeworks(String keyword, Integer status, long pageNum, long pageSize);

    /**
     * 新增 / 修改作业。
     */
    HomeworkVO saveHomework(HomeworkSaveReq req);

    /**
     * 发布作业并通知班级学生。
     */
    void publishHomework(Long id);

    /**
     * 删除作业。
     */
    void deleteHomework(Long id);

    /**
     * 学生提交 / 更新作业。
     */
    void submitHomework(Long id, HomeworkSubmitReq req);

    /**
     * 教师查看某作业的提交列表。
     */
    List<HomeworkSubmissionVO> listSubmissions(Long id);

    /**
     * 教师批改作业并通知学生。
     */
    void gradeSubmission(Long id, Long submissionId, HomeworkGradeReq req);
}
