package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 学习时长统计视图对象。
 *
 * @author exam
 */
@Data
public class StudyDurationVO implements Serializable {

    /** 累计学习时长（秒） */
    private Long totalSeconds;

    /** 今日学习时长（秒） */
    private Long todaySeconds;

    /** 近 N 日学习时长趋势 */
    private List<DurationPointVO> trend;
}
