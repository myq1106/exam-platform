package com.exam.service;

import com.exam.dto.req.CourseMaterialSaveReq;
import com.exam.vo.CourseMaterialVO;

import java.util.List;

/**
 * 课程资料 Service。
 *
 * @author exam
 */
public interface CourseMaterialService {

    /**
     * 查询课程资料列表。
     */
    List<CourseMaterialVO> listByCourse(Long courseId);

    /**
     * 上传/保存课程资料（教师、管理员）。
     */
    void saveMaterial(CourseMaterialSaveReq req);

    /**
     * 删除课程资料（上传人或管理员）。
     */
    void deleteMaterial(Long id);
}
