package com.example.attendance.service.impl;

import com.example.attendance.common.BusinessException;
import com.example.attendance.dto.ApprovalRequestDTO;
import com.example.attendance.dto.BatchApprovalDTO;
import com.example.attendance.entity.*;
import com.example.attendance.mapper.*;
import com.example.attendance.service.ApprovalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

    private final ApprovalLogMapper approvalLogMapper;
    private final LeaveRequestMapper leaveRequestMapper;
    private final BusinessTripMapper businessTripMapper;
    private final LeaveBalanceMapper leaveBalanceMapper;
    private final LeaveTypeMapper leaveTypeMapper;
    private final UserMapper userMapper;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional
    public ApprovalLog approve(ApprovalRequestDTO dto, Long approverId) {
        String requestType = dto.getRequestType();
        Long requestId = dto.getRequestId();
        String action = dto.getAction();

        // 1. 校验申请存在且状态正确
        if (ApprovalLog.REQUEST_TYPE_LEAVE.equals(requestType)) {
            return processLeaveApproval(requestId, approverId, action, dto.getComment(), dto.getInternalNote());
        } else if (ApprovalLog.REQUEST_TYPE_BUSINESS_TRIP.equals(requestType)) {
            return processTripApproval(requestId, approverId, action, dto.getComment(), dto.getInternalNote());
        } else {
            throw BusinessException.badRequest("无效的申请类型: " + requestType);
        }
    }

    @Override
    @Transactional
    public Map<String, Object> batchApprove(BatchApprovalDTO dto, Long approverId) {
        int success = 0;
        List<String> errors = new ArrayList<>();

        for (Long requestId : dto.getRequestIds()) {
            try {
                ApprovalRequestDTO req = new ApprovalRequestDTO();
                req.setRequestId(requestId);
                req.setRequestType(dto.getRequestType());
                req.setAction(ApprovalLog.ACTION_APPROVED);
                req.setComment(dto.getComment());
                approve(req, approverId);
                success++;
            } catch (Exception e) {
                errors.add("ID=" + requestId + ": " + e.getMessage());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", dto.getRequestIds().size());
        result.put("success", success);
        result.put("failed", errors.size());
        result.put("errors", errors);
        return result;
    }

    @Override
    public List<ApprovalLog> getApprovalLogs(String requestType, Long requestId) {
        return approvalLogMapper.selectByRequest(requestType, requestId);
    }

    @Override
    public List<ApprovalLog> getMyApprovalHistory(Long approverId) {
        return approvalLogMapper.selectByApprover(approverId);
    }

    // ==================== 私有方法 ====================

    private ApprovalLog processLeaveApproval(Long requestId, Long approverId,
                                              String action, String comment, String internalNote) {
        LeaveRequest request = leaveRequestMapper.selectById(requestId);
        if (request == null) throw BusinessException.notFound("请假申请不存在");
        if (!LeaveRequest.STATUS_PENDING.equals(request.getStatus())) {
            throw BusinessException.conflict("该申请已被处理，当前状态: " + request.getStatus());
        }

        // 校验审批动作
        if (!ApprovalLog.ACTION_APPROVED.equals(action) && !ApprovalLog.ACTION_REJECTED.equals(action)) {
            throw BusinessException.badRequest("无效的审批动作: " + action);
        }
        if (ApprovalLog.ACTION_REJECTED.equals(action) && (comment == null || comment.isBlank())) {
            throw BusinessException.badRequest("驳回申请时，审批意见为必填项");
        }

        // 更新状态
        String newStatus = ApprovalLog.ACTION_APPROVED.equals(action)
                ? LeaveRequest.STATUS_APPROVED : LeaveRequest.STATUS_REJECTED;
        request.setStatus(newStatus);
        leaveRequestMapper.updateOne(request);

        // 审批通过 → 扣额度
        if (ApprovalLog.ACTION_APPROVED.equals(action)) {
            deductLeaveBalance(request.getUserId(), request.getLeaveTypeId(), request.getTotalDays());
        }

        // 记录审批日志
        ApprovalLog logEntry = new ApprovalLog();
        logEntry.setRequestType(ApprovalLog.REQUEST_TYPE_LEAVE);
        logEntry.setRequestId(requestId);
        logEntry.setApproverId(approverId);
        logEntry.setApprovalLevel(1);
        logEntry.setAction(action);
        logEntry.setComment(comment);
        logEntry.setInternalNote(internalNote);
        approvalLogMapper.insertOne(logEntry);

        // 通知申请人
        sendResultNotification(request.getUserId(), "leave_request", requestId,
                ApprovalLog.ACTION_APPROVED.equals(action) ? "通过" : "驳回",
                request.getStartDate(), request.getEndDate(), comment);

        log.info("请假审批完成: requestId={}, action={}, approverId={}", requestId, action, approverId);
        return logEntry;
    }

    private ApprovalLog processTripApproval(Long requestId, Long approverId,
                                             String action, String comment, String internalNote) {
        BusinessTrip request = businessTripMapper.selectById(requestId);
        if (request == null) throw BusinessException.notFound("出差申请不存在");
        if (!BusinessTrip.STATUS_PENDING.equals(request.getStatus())) {
            throw BusinessException.conflict("该申请已被处理，当前状态: " + request.getStatus());
        }

        if (!ApprovalLog.ACTION_APPROVED.equals(action) && !ApprovalLog.ACTION_REJECTED.equals(action)) {
            throw BusinessException.badRequest("无效的审批动作: " + action);
        }
        if (ApprovalLog.ACTION_REJECTED.equals(action) && (comment == null || comment.isBlank())) {
            throw BusinessException.badRequest("驳回申请时，审批意见为必填项");
        }

        String newStatus = ApprovalLog.ACTION_APPROVED.equals(action)
                ? BusinessTrip.STATUS_APPROVED : BusinessTrip.STATUS_REJECTED;
        request.setStatus(newStatus);
        businessTripMapper.updateOne(request);

        ApprovalLog logEntry = new ApprovalLog();
        logEntry.setRequestType(ApprovalLog.REQUEST_TYPE_BUSINESS_TRIP);
        logEntry.setRequestId(requestId);
        logEntry.setApproverId(approverId);
        logEntry.setApprovalLevel(1);
        logEntry.setAction(action);
        logEntry.setComment(comment);
        logEntry.setInternalNote(internalNote);
        approvalLogMapper.insertOne(logEntry);

        sendResultNotification(request.getUserId(), "business_trip", requestId,
                ApprovalLog.ACTION_APPROVED.equals(action) ? "通过" : "驳回",
                request.getStartDate(), request.getEndDate(), comment);

        log.info("出差审批完成: requestId={}, action={}, approverId={}", requestId, action, approverId);
        return logEntry;
    }

    private void deductLeaveBalance(Long userId, Long leaveTypeId, BigDecimal days) {
        int year = LocalDate.now().getYear();
        LeaveBalance balance = leaveBalanceMapper.selectByUserTypeYear(userId, leaveTypeId, year);
        if (balance == null) {
            // 首次审批：自动初始化额度记录
            LeaveType lt = leaveTypeMapper.selectById(leaveTypeId);
            balance = new LeaveBalance();
            balance.setUserId(userId);
            balance.setLeaveTypeId(leaveTypeId);
            balance.setYear(year);
            balance.setTotalDays(lt != null ? lt.getDefaultDays() : days);
            balance.setUsedDays(new java.math.BigDecimal("0"));
            leaveBalanceMapper.insertOne(balance);
        }
        balance.setUsedDays(balance.getUsedDays().add(days));
        leaveBalanceMapper.updateOne(balance);
    }

    private void sendResultNotification(Long userId, String relatedType, Long relatedId,
                                         String actionName, LocalDate start, LocalDate end, String comment) {
        Notification notif = new Notification();
        notif.setUserId(userId);
        notif.setType(Notification.TYPE_APPROVAL_RESULT);
        notif.setTitle("申请审批结果");
        notif.setContent(String.format("您的申请（%s ~ %s）已被%s。%s",
                start, end, actionName,
                comment != null ? "审批意见: " + comment : ""));
        notif.setRelatedType(relatedType);
        notif.setRelatedId(relatedId);
        notificationMapper.insertOne(notif);
    }
}
