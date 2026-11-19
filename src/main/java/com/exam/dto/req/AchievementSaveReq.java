package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 成就定义新增/修改入参（管理员）。
 *
 * @author exam
 */
@Data
public class AchievementSaveReq {

    /** 成就 id（修改时必填） */
    private Long id;

    /** 成就编码 */
    @NotBlank(message = "成就编码不能为空")
    private String code;

    /** 成就名称 */
    @NotBlank(message = "成就名称不能为空")
    private String name;

    /** 成就说明 */
    private String description;

    /** 图标（emoji） */
    private String icon;

    /** 条件类型 */
    @NotNull(message = "条件类型不能为空")
    private Integer conditionType;

    /** 达成阈值 */
    @NotNull(message = "达成阈值不能为空")
    private Integer conditionValue;

    /** 解锁奖励积分 */
    private Integer rewardPoints;
}
