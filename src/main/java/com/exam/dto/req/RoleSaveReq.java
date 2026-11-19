package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 角色新增 / 修改入参。
 *
 * @author exam
 */
@Data
public class RoleSaveReq {

    /** 角色 id（修改时必填） */
    private Long id;

    /** 角色名称 */
    @NotBlank(message = "角色名称不能为空")
    private String roleName;

    /** 角色标识，仅新增时使用 */
    private String roleKey;

    /** 状态：1 启用 0 禁用 */
    private Integer status;
}
