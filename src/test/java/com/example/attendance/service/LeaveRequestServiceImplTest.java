package com.example.attendance.service;

import com.example.attendance.common.BusinessException;
import com.example.attendance.dto.LeaveRequestDTO;
import com.example.attendance.entity.LeaveBalance;
import com.example.attendance.entity.LeaveRequest;
import com.example.attendance.entity.LeaveType;
import com.example.attendance.entity.User;
import com.example.attendance.mapper.*;
import com.example.attendance.service.impl.LeaveRequestServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("LeaveRequestServiceImpl — 请假申请服务测试")
class LeaveRequestServiceImplTest {

    @Mock private LeaveRequestMapper leaveRequestMapper;
    @Mock private LeaveTypeMapper leaveTypeMapper;
    @Mock private LeaveBalanceMapper leaveBalanceMapper;
    @Mock private UserMapper userMapper;
    @Mock private NotificationMapper notificationMapper;

    @InjectMocks
    private LeaveRequestServiceImpl service;

    private static final Long USER_ID = 1001L;
    private static final Long LEAVE_TYPE_ID = 1L;

    @Nested
    @DisplayName("✅ 正常提交")
    class HappyPath {
        @Test
        @DisplayName("额度充足、无冲突 → 提交成功")
        void shouldSubmitSuccessfully() {
            LeaveType lt = buildLeaveType();
            LeaveBalance balance = new LeaveBalance();
            balance.setTotalDays(new BigDecimal("5.0"));
            balance.setUsedDays(new BigDecimal("1.0"));

            when(leaveTypeMapper.selectById(LEAVE_TYPE_ID)).thenReturn(lt);
            when(leaveRequestMapper.selectConflicting(any(), any(), any())).thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt())).thenReturn(balance);
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(buildUser());

            LeaveRequestDTO dto = buildDTO();
            LeaveRequest result = service.submit(dto, USER_ID);

            assertThat(result).isNotNull();
            assertThat(result.getUserId()).isEqualTo(USER_ID);
            assertThat(result.getStatus()).isEqualTo(LeaveRequest.STATUS_PENDING);
            assertThat(result.getRequestNo()).startsWith("LV-");

            verify(leaveRequestMapper).insertOne(any());
        }
    }

    @Nested
    @DisplayName("❌ 校验失败")
    class ValidationErrors {
        @Test
        @DisplayName("请假类型不存在 → 抛异常")
        void shouldRejectInvalidLeaveType() {
            when(leaveTypeMapper.selectById(99L)).thenReturn(null);
            LeaveRequestDTO dto = buildDTO(); dto.setLeaveTypeId(99L);

            assertThatThrownBy(() -> service.submit(dto, USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("请假类型无效");
            verify(leaveRequestMapper, never()).insertOne(any());
        }

        @Test
        @DisplayName("结束日期早于开始日期 → 抛异常")
        void shouldRejectInvalidDates() {
            LeaveRequestDTO dto = buildDTO();
            dto.setEndDate(LocalDate.now().plusDays(1));
            dto.setStartDate(LocalDate.now().plusDays(5));

            assertThatThrownBy(() -> service.submit(dto, USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("结束日期不能早于开始日期");
        }

        @Test
        @DisplayName("日期冲突 → 抛 BusinessException(409)")
        void shouldRejectDateConflict() {
            LeaveType lt = buildLeaveType();
            when(leaveTypeMapper.selectById(LEAVE_TYPE_ID)).thenReturn(lt);

            LeaveRequest conflict = new LeaveRequest();
            conflict.setStartDate(LocalDate.now().plusDays(2));
            conflict.setEndDate(LocalDate.now().plusDays(6));
            conflict.setStatus("pending");
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(java.util.List.of(conflict));

            LeaveRequestDTO dto = buildDTO();
            assertThatThrownBy(() -> service.submit(dto, USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .extracting("code").isEqualTo(409);
            verify(leaveRequestMapper, never()).insertOne(any());
        }

        @Test
        @DisplayName("额度不足 → 抛异常")
        void shouldRejectInsufficientBalance() {
            LeaveType lt = buildLeaveType();
            lt.setAllowOverdraft(0);
            LeaveBalance balance = new LeaveBalance();
            balance.setTotalDays(new BigDecimal("3.0"));
            balance.setUsedDays(new BigDecimal("2.5"));  // 只剩0.5天，但需要3天

            when(leaveTypeMapper.selectById(LEAVE_TYPE_ID)).thenReturn(lt);
            when(leaveRequestMapper.selectConflicting(any(), any(), any())).thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt())).thenReturn(balance);

            LeaveRequestDTO dto = buildDTO();
            assertThatThrownBy(() -> service.submit(dto, USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("额度不足");
        }
    }

    @Nested
    @DisplayName("🔄 撤回操作")
    class Withdraw {
        @Test
        @DisplayName("待审批状态 → 撤回成功")
        void shouldWithdrawSuccessfully() {
            LeaveRequest req = new LeaveRequest();
            req.setId(100L);
            req.setUserId(USER_ID);
            req.setStatus(LeaveRequest.STATUS_PENDING);

            when(leaveRequestMapper.selectById(100L)).thenReturn(req);

            service.withdraw(100L, USER_ID);

            assertThat(req.getStatus()).isEqualTo(LeaveRequest.STATUS_WITHDRAWN);
            verify(leaveRequestMapper).updateOne(req);
        }

        @Test
        @DisplayName("非待审批状态 → 撤回失败")
        void shouldRejectWithdrawWhenNotPending() {
            LeaveRequest req = new LeaveRequest();
            req.setId(100L);
            req.setUserId(USER_ID);
            req.setStatus(LeaveRequest.STATUS_APPROVED);

            when(leaveRequestMapper.selectById(100L)).thenReturn(req);

            assertThatThrownBy(() -> service.withdraw(100L, USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("只有待审批");
        }
    }

    private LeaveRequestDTO buildDTO() {
        LeaveRequestDTO dto = new LeaveRequestDTO();
        dto.setLeaveTypeId(LEAVE_TYPE_ID);
        dto.setStartDate(LocalDate.now().plusDays(3));
        dto.setEndDate(LocalDate.now().plusDays(5));
        dto.setReason("个人事务");
        return dto;
    }

    private LeaveType buildLeaveType() {
        LeaveType lt = new LeaveType();
        lt.setId(LEAVE_TYPE_ID);
        lt.setName("年假");
        lt.setDefaultDays(new BigDecimal("5.0"));
        lt.setIsEnabled(1);
        lt.setAllowOverdraft(0);
        lt.setApprovalLevel(1);
        return lt;
    }

    private User buildUser() {
        User u = new User();
        u.setId(USER_ID);
        u.setRealName("张三");
        u.setManagerId(2L);
        return u;
    }
}
