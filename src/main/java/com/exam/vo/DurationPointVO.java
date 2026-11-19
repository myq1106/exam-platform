package com.exam.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 每日学习时长数据点。
 *
 * @author exam
 */
@Data
public class DurationPointVO implements Serializable {

    /** 日期 yyyy-MM-dd */
    private String date;

    /** 当日学习时长（秒） */
    private Long seconds;
}
