package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.req.AutoPaperReq;
import com.exam.dto.req.PaperCreateReq;
import com.exam.dto.req.PaperUpdateReq;
import com.exam.entity.Paper;
import com.exam.vo.PaperDetailVO;
import com.exam.vo.PaperVO;

import java.util.List;

/**
 * 试卷 Service。
 *
 * @author exam
 */
public interface PaperService extends IService<Paper> {

    /**
     * 教师创建试卷（组卷），返回试卷展示对象。
     */
    PaperVO createPaper(PaperCreateReq req);

    /**
     * 教师发布试卷。
     */
    void publishPaper(Long id);

    /**
     * 教师分页查询自己创建的试卷。
     */
    Page<PaperVO> pageMyPapers(long pageNum, long pageSize);

    /**
     * 学生查看本班已发布试卷列表。
     */
    List<PaperVO> listStudentPapers();

    /**
     * 获取试卷详情（学生端对参考答案脱敏，且只能查看本班已发布试卷）。
     */
    PaperDetailVO getPaperDetail(Long id);

    /**
     * 智能组卷：按题型数量 + 知识点/难度从已审核题库随机抽题生成试卷（未发布）。
     */
    PaperVO autoGeneratePaper(AutoPaperReq req);

    /**
     * 删除试卷（仅未发布且为创建者/管理员）。
     */
    void deletePaper(Long id);

    /**
     * 复制试卷（生成未发布副本，题目与分值保持一致）。
     */
    PaperVO copyPaper(Long id);

    /**
     * 修改考试安排（名称 / 开放时间 / 限时 / 重考次数）。
     */
    PaperVO updatePaper(PaperUpdateReq req);
}
