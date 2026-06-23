package com.example.attendance.service;

import com.example.attendance.dto.ApprovalRequestDTO;
import com.example.attendance.dto.BatchApprovalDTO;
import com.example.attendance.entity.ApprovalLog;

import java.util.List;
import java.util.Map;

public interface ApprovalService {
    ApprovalLog approve(ApprovalRequestDTO dto, Long approverId);
    Map<String, Object> batchApprove(BatchApprovalDTO dto, Long approverId);
    List<ApprovalLog> getApprovalLogs(String requestType, Long requestId);
    List<ApprovalLog> getMyApprovalHistory(Long approverId);
}
