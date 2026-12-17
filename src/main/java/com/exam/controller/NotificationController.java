package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.dto.req.BroadcastReq;
import com.exam.entity.Notification;
import com.exam.service.NotificationService;
import com.exam.service.NotificationStreamService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 消息通知接口（所有登录用户）。
 *
 * @author exam
 */
@Tag(name = "消息通知")
@RestController
@RequestMapping("/notification")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationStreamService notificationStreamService;

    @Operation(summary = "实时消息订阅（SSE）")
    @PreAuthorize("isAuthenticated()")
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return notificationStreamService.subscribe(SecurityUtil.getCurrentUserId());
    }

    @Operation(summary = "我的通知分页")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/page")
    public Result<Page<Notification>> page(@RequestParam(defaultValue = "1") long pageNum,
                                           @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(notificationService.pageMy(pageNum, pageSize));
    }

    @Operation(summary = "未读数量")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        return Result.success(notificationService.unreadCount());
    }

    @Operation(summary = "标记单条已读")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/read")
    public Result<Void> read(@PathVariable Long id) {
        notificationService.markRead(id);
        return Result.success();
    }

    @Operation(summary = "全部标记已读")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/read-all")
    public Result<Void> readAll() {
        notificationService.markAllRead();
        return Result.success();
    }

    @Operation(summary = "系统公告广播（管理员）")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/broadcast")
    public Result<Integer> broadcast(@Valid @RequestBody BroadcastReq req) {
        return Result.success(notificationService.broadcast(req.getTitle(), req.getContent(), req.getRoleKey()));
    }
}
