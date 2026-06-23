package com.example.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.dto.LeaveRequestDTO;
import com.example.attendance.entity.LeaveRequest;

import java.util.Map;

public interface LeaveRequestService {
    LeaveRequest submit(LeaveRequestDTO dto, Long userId);
    void withdraw(Long id, Long userId);
    LeaveRequest getById(Long id);
    Page<LeaveRequest> listByUser(Long userId, int page, int size, String status);
    Page<LeaveRequest> listPending(Long managerId, int page, int size);
    Page<LeaveRequest> listAllPending(int page, int size);
    Map<String, Object> getBalance(Long userId, int year);
}
