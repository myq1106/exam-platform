package com.exam.dto.req;

import lombok.Data;

import java.util.List;

/**
 * 角色权限分配入参。
 *
 * @author exam
 */
@Data
public class RolePermissionReq {

    /** 权限 id 集合 */
    private List<Long> permissionIds;
}
