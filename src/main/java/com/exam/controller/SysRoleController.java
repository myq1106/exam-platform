package com.exam.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.dto.req.RolePermissionReq;
import com.exam.dto.req.RoleSaveReq;
import com.exam.entity.SysRole;
import com.exam.entity.SysRolePermission;
import com.exam.exception.BusinessException;
import com.exam.service.SysRolePermissionService;
import com.exam.service.SysRoleService;
import com.exam.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色与权限管理接口（仅管理员）。
 *
 * @author exam
 */
@Tag(name = "角色权限管理")
@RestController
@RequestMapping("/sys/role")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SysRoleController {

    private final SysRoleService sysRoleService;
    private final SysRolePermissionService sysRolePermissionService;

    @Operation(summary = "角色列表")
    @GetMapping("/list")
    public Result<List<SysRole>> list() {
        return Result.success(sysRoleService.list(new LambdaQueryWrapper<SysRole>()
                .orderByAsc(SysRole::getId)));
    }

    @Operation(summary = "新增 / 修改角色")
    @PostMapping("/save")
    public Result<SysRole> save(@Validated @RequestBody RoleSaveReq req) {
        SysRole role;
        if (req.getId() == null) {
            String roleKey = StrUtil.blankToDefault(req.getRoleKey(), "").trim().toUpperCase();
            if (roleKey.isEmpty()) {
                throw new BusinessException("角色标识不能为空");
            }
            boolean exists = sysRoleService.count(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getRoleKey, roleKey)) > 0;
            if (exists) {
                throw new BusinessException("角色标识已存在");
            }
            role = new SysRole();
            role.setRoleKey(roleKey);
            role.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        } else {
            role = sysRoleService.getById(req.getId());
            if (role == null) {
                throw new BusinessException("角色不存在");
            }
            if (req.getStatus() != null) {
                role.setStatus(req.getStatus());
            }
        }
        role.setRoleName(req.getRoleName());
        sysRoleService.saveOrUpdate(role);
        return Result.success(role);
    }

    @Operation(summary = "角色已分配的权限 id 列表")
    @GetMapping("/{id}/permissions")
    public Result<List<Long>> permissions(@PathVariable Long id) {
        if (sysRoleService.getById(id) == null) {
            throw new BusinessException("角色不存在");
        }
        List<Long> permissionIds = sysRolePermissionService.list(new LambdaQueryWrapper<SysRolePermission>()
                        .eq(SysRolePermission::getRoleId, id))
                .stream().map(SysRolePermission::getPermissionId).toList();
        return Result.success(permissionIds);
    }

    @Operation(summary = "保存角色权限")
    @PostMapping("/{id}/permissions")
    public Result<Void> savePermissions(@PathVariable Long id, @RequestBody RolePermissionReq req) {
        if (sysRoleService.getById(id) == null) {
            throw new BusinessException("角色不存在");
        }
        sysRolePermissionService.remove(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, id));
        List<Long> permissionIds = req.getPermissionIds();
        if (permissionIds != null && !permissionIds.isEmpty()) {
            List<SysRolePermission> list = permissionIds.stream().distinct().map(permissionId -> {
                SysRolePermission rp = new SysRolePermission();
                rp.setRoleId(id);
                rp.setPermissionId(permissionId);
                return rp;
            }).toList();
            sysRolePermissionService.saveBatch(list);
        }
        return Result.success();
    }
}
