package com.example.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.Result;
import com.example.attendance.entity.Notification;
import com.example.attendance.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "消息通知", description = "站内通知查询、已读标记")
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "通知列表")
    @GetMapping
    public Result<Page<Notification>> list(
            @RequestAttribute("userId") Long userId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "已读筛选: 0=未读 1=已读") @RequestParam(required = false) Integer isRead) {
        return Result.ok(notificationService.listByUser(userId, page, size, isRead));
    }

    @Operation(summary = "未读数量")
    @GetMapping("/unread-count")
    public Result<Long> unreadCount(@RequestAttribute("userId") Long userId) {
        return Result.ok(notificationService.countUnread(userId));
    }

    @Operation(summary = "标记已读")
    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id,
                                  @RequestAttribute("userId") Long userId) {
        notificationService.markAsRead(id, userId);
        return Result.ok(null);
    }

    @Operation(summary = "全部已读")
    @PutMapping("/read-all")
    public Result<Void> markAllRead(@RequestAttribute("userId") Long userId) {
        notificationService.markAllRead(userId);
        return Result.ok(null);
    }
}
