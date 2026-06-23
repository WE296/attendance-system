package com.example.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.entity.Notification;

public interface NotificationService {
    Page<Notification> listByUser(Long userId, int page, int size, Integer isRead);
    void markAsRead(Long id, Long userId);
    void markAllRead(Long userId);
    long countUnread(Long userId);
}
