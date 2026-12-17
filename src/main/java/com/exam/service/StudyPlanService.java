package com.exam.service;

import com.exam.dto.req.StudyPlanSaveReq;
import com.exam.vo.StudyPlanVO;

import java.util.List;

/**
 * 学生学习计划 Service。
 *
 * @author exam
 */
public interface StudyPlanService {

    /**
     * 今日学习计划（未设置时返回目标为 0 的空计划，并附带今日实际学习时长）。
     */
    StudyPlanVO today();

    /**
     * 保存今日学习计划（同一天重复保存为更新）。
     */
    StudyPlanVO save(StudyPlanSaveReq req);

    /**
     * 最近 N 天的计划与达成情况。
     */
    List<StudyPlanVO> recent(int days);
}
