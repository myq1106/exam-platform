package com.exam.dto.req;

import lombok.Data;

import java.util.List;

/**
 * 用户角色分配入参。
 *
 * @author exam
 */
@Data
public class UserRoleReq {

    /** 角色 id 集合 */
    private List<Long> roleIds;
}
