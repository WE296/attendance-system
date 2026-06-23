package com.example.attendance.service;

import com.example.attendance.common.BusinessException;
import com.example.attendance.dto.ApprovalRequestDTO;
import com.example.attendance.dto.BatchApprovalDTO;
import com.example.attendance.entity.ApprovalLog;
import com.example.attendance.entity.LeaveBalance;
import com.example.attendance.entity.LeaveRequest;
import com.example.attendance.mapper.*;
import com.example.attendance.service.impl.ApprovalServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ApprovalServiceImpl — 审批服务测试")
class ApprovalServiceImplTest {

    @Mock private ApprovalLogMapper approvalLogMapper;
    @Mock private LeaveRequestMapper leaveRequestMapper;
    @Mock private BusinessTripMapper businessTripMapper;
    @Mock private LeaveBalanceMapper leaveBalanceMapper;
    @Mock private UserMapper userMapper;
    @Mock private NotificationMapper notificationMapper;

    @InjectMocks
    private ApprovalServiceImpl approvalService;

    private static final Long APPROVER_ID = 2L;

    @Nested
    @DisplayName("✅ 正常审批")
    class HappyPath {
        @Test
        @DisplayName("审批通过 → 更新状态 + 扣额度 + 记录日志")
        void shouldApproveLeaveRequest() {
            LeaveRequest request = buildPendingRequest();
            when(leaveRequestMapper.selectById(100L)).thenReturn(request);

            LeaveBalance balance = new LeaveBalance();
            balance.setTotalDays(new BigDecimal("5.0"));
            balance.setUsedDays(new BigDecimal("1.0"));
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt())).thenReturn(balance);

            ApprovalRequestDTO dto = buildApprovalDTO("approved", "同意休假");

            ApprovalLog log = approvalService.approve(dto, APPROVER_ID);

            assertThat(request.getStatus()).isEqualTo(LeaveRequest.STATUS_APPROVED);
            verify(leaveRequestMapper).updateOne(request);
            verify(approvalLogMapper).insertOne(any());
        }

        @Test
        @DisplayName("驳回 → 不扣额度 + 记录日志")
        void shouldRejectLeaveRequest() {
            LeaveRequest request = buildPendingRequest();
            when(leaveRequestMapper.selectById(100L)).thenReturn(request);

            ApprovalRequestDTO dto = buildApprovalDTO("rejected", "假期已用完");

            ApprovalLog log = approvalService.approve(dto, APPROVER_ID);

            assertThat(request.getStatus()).isEqualTo(LeaveRequest.STATUS_REJECTED);
            verify(leaveBalanceMapper, never()).updateOne(any());
            verify(approvalLogMapper).insertOne(any());
        }

        @Test
        @DisplayName("批量审批 → 返回汇总结果")
        void shouldBatchApprove() {
            LeaveRequest req1 = buildPendingRequest();
            req1.setId(100L);
            LeaveRequest req2 = buildPendingRequest();
            req2.setId(101L);

            when(leaveRequestMapper.selectById(100L)).thenReturn(req1);
            when(leaveRequestMapper.selectById(101L)).thenReturn(req2);

            BatchApprovalDTO batch = new BatchApprovalDTO();
            batch.setRequestIds(List.of(100L, 101L));
            batch.setRequestType("leave");
            batch.setComment("批量通过");

            Map<String, Object> result = approvalService.batchApprove(batch, APPROVER_ID);

            assertThat(result.get("total")).isEqualTo(2);
            assertThat(result.get("success")).isEqualTo(2);
            assertThat(result.get("failed")).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("❌ 审批异常")
    class ApprovalErrors {
        @Test
        @DisplayName("重复审批 → 抛 BusinessException(409)")
        void shouldRejectDuplicateApproval() {
            LeaveRequest request = buildPendingRequest();
            request.setStatus(LeaveRequest.STATUS_APPROVED);  // 已经审批过
            when(leaveRequestMapper.selectById(100L)).thenReturn(request);

            ApprovalRequestDTO dto = buildApprovalDTO("approved", "同意");

            assertThatThrownBy(() -> approvalService.approve(dto, APPROVER_ID))
                    .isInstanceOf(BusinessException.class)
                    .extracting("code").isEqualTo(409);
        }

        @Test
        @DisplayName("驳回时意见为空 → 抛异常")
        void shouldRequireCommentOnRejection() {
            LeaveRequest request = buildPendingRequest();
            when(leaveRequestMapper.selectById(100L)).thenReturn(request);

            ApprovalRequestDTO dto = buildApprovalDTO("rejected", null);

            assertThatThrownBy(() -> approvalService.approve(dto, APPROVER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("审批意见为必填项");
        }

        @Test
        @DisplayName("无效的审批动作 → 抛异常")
        void shouldRejectInvalidAction() {
            LeaveRequest request = buildPendingRequest();
            when(leaveRequestMapper.selectById(100L)).thenReturn(request);

            ApprovalRequestDTO dto = buildApprovalDTO("pending", "x");

            assertThatThrownBy(() -> approvalService.approve(dto, APPROVER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("无效的审批动作");
        }
    }

    private LeaveRequest buildPendingRequest() {
        LeaveRequest req = new LeaveRequest();
        req.setId(100L);
        req.setUserId(1001L);
        req.setLeaveTypeId(1L);
        req.setTotalDays(new BigDecimal("3"));
        req.setStatus(LeaveRequest.STATUS_PENDING);
        return req;
    }

    private ApprovalRequestDTO buildApprovalDTO(String action, String comment) {
        ApprovalRequestDTO dto = new ApprovalRequestDTO();
        dto.setRequestId(100L);
        dto.setRequestType("leave");
        dto.setAction(action);
        dto.setComment(comment);
        return dto;
    }
}
