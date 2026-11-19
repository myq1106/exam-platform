package com.exam.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 试卷展示对象（列表/基础信息）。
 *
 * @author exam
 */
@Data
public class PaperVO implements Serializable {

    /** 试卷 id */
    private Long id;

    /** 试卷名称 */
    private String paperName;

    /** 班级 id */
    private Long classId;

    /** 发布班级 id 集合 */
    private List<Long> classIds;

    /** 发布班级名称集合 */
    private List<String> classNames;

    /** 试卷类型：1 练习 2 考试 */
    private Integer paperType;

    /** 开放时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    /** 截止时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /** 限时分钟 */
    private Integer limitMinutes;

    /** 是否允许重考：0 否 1 是 */
    private Integer allowRetake;

    /** 最大作答次数 */
    private Integer maxAttempts;

    /** 总分 */
    private BigDecimal totalScore;

    /** 状态：0 未发布 1 已发布 */
    private Integer status;

    /** 来源：0 教师组卷 1 学生自练 */
    private Integer source;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
