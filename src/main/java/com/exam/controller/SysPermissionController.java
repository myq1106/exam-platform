package com.exam.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.entity.SysPermission;
import com.exam.service.SysPermissionService;
import com.exam.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限清单接口（仅管理员）。
 *
 * @author exam
 */
@Tag(name = "权限清单")
@RestController
@RequestMapping("/sys/permission")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SysPermissionController {

    private final SysPermissionService sysPermissionService;

    @Operation(summary = "全部权限（平铺，前端组装树）")
    @GetMapping("/list")
    public Result<List<SysPermission>> list() {
        return Result.success(sysPermissionService.list(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getParentId)
                .orderByAsc(SysPermission::getId)));
    }
}
