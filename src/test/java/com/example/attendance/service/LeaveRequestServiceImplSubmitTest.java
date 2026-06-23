package com.example.attendance.service;

import com.example.attendance.common.BusinessException;
import com.example.attendance.dto.LeaveRequestDTO;
import com.example.attendance.entity.LeaveBalance;
import com.example.attendance.entity.LeaveRequest;
import com.example.attendance.entity.LeaveType;
import com.example.attendance.entity.User;
import com.example.attendance.mapper.LeaveBalanceMapper;
import com.example.attendance.mapper.LeaveRequestMapper;
import com.example.attendance.mapper.LeaveTypeMapper;
import com.example.attendance.mapper.NotificationMapper;
import com.example.attendance.mapper.UserMapper;
import com.example.attendance.service.impl.LeaveRequestServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * LeaveRequestServiceImpl.submit() 单元测试
 * <p>
 * 测试框架：JUnit 5 + Mockito + AssertJ
 * <p>
 * 被测方法调用链：
 * {@code submit(dto, userId)} →
 *   1. 查 leave_types（校验类型存在且启用）
 *   2. validateDates()（内存校验：结束≥开始、开始≥今天）
 *   3. calcDays()（天数计算：全天/半天）
 *   4. checkConflict()（查 leave_requests 冲突）
 *   5. checkBalance()（查 leave_balances 额度）
 *   6. generateRequestNo()（生成单号）
 *   7. insert()（持久化）
 *   8. sendApprovalNotification()（通知经理）
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("LeaveRequestServiceImpl.submit() 单元测试")
class LeaveRequestServiceImplSubmitTest {

    // ============ 测试常量 ============
    private static final Long USER_ID = 1001L;
    private static final Long MANAGER_ID = 1002L;
    private static final Long TYPE_ANNUAL = 1L;   // 年假（不允许超额）
    private static final Long TYPE_SICK = 2L;      // 病假（允许超额）
    private static final Long TYPE_DISABLED = 99L;  // 已禁用的类型
    private static final Long TYPE_NOT_EXISTS = 999L;

    private static final LocalDate TODAY = LocalDate.now();
    private static final LocalDate D2 = TODAY.plusDays(2);
    private static final LocalDate D3 = TODAY.plusDays(3);
    private static final LocalDate D4 = TODAY.plusDays(4);
    private static final LocalDate D5 = TODAY.plusDays(5);
    private static final LocalDate D6 = TODAY.plusDays(6);
    private static final LocalDate D7 = TODAY.plusDays(7);
    private static final LocalDate D10 = TODAY.plusDays(10);

    @Mock
    private LeaveRequestMapper leaveRequestMapper;
    @Mock
    private LeaveTypeMapper leaveTypeMapper;
    @Mock
    private LeaveBalanceMapper leaveBalanceMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private NotificationMapper notificationMapper;

    @InjectMocks
    private LeaveRequestServiceImpl service;

    // ============ 辅助工厂方法 ============

    /** 标准请假类型：年假 5 天，不允许超额，已启用 */
    private static LeaveType annualType() {
        LeaveType lt = new LeaveType();
        lt.setId(TYPE_ANNUAL);
        lt.setName("年假");
        lt.setDefaultDays(new BigDecimal("5.0"));
        lt.setIsEnabled(1);
        lt.setAllowOverdraft(0);
        lt.setApprovalLevel(1);
        return lt;
    }

    /** 允许超额的类型：病假 */
    private static LeaveType sickType() {
        LeaveType lt = new LeaveType();
        lt.setId(TYPE_SICK);
        lt.setName("病假");
        lt.setDefaultDays(new BigDecimal("3.0"));
        lt.setIsEnabled(1);
        lt.setAllowOverdraft(1);          // 允许超额 → 跳过额度校验
        lt.setRequireAttachment(1);
        return lt;
    }

    /** 标准 DTO：3天后开始，5天后结束，共3天 */
    private static LeaveRequestDTO validDTO() {
        LeaveRequestDTO dto = new LeaveRequestDTO();
        dto.setLeaveTypeId(TYPE_ANNUAL);
        dto.setStartDate(D3);
        dto.setEndDate(D5);
        dto.setReason("个人事务处理");
        return dto;
    }

    /** 额度充足 */
    private static LeaveBalance sufficientBalance() {
        LeaveBalance b = new LeaveBalance();
        b.setTotalDays(new BigDecimal("5.0"));
        b.setUsedDays(new BigDecimal("1.0"));   // 剩余 4.0 天
        return b;
    }

    /** 申请人 */
    private static User applicant() {
        User u = new User();
        u.setId(USER_ID);
        u.setRealName("张三");
        u.setManagerId(MANAGER_ID);
        return u;
    }

    /** 经理 */
    private static User manager() {
        User u = new User();
        u.setId(MANAGER_ID);
        u.setRealName("王经理");
        return u;
    }

    // ================================================================
    // ✅ 正常提交场景
    // ================================================================

    @Nested
    @DisplayName("✅ 正常提交")
    class HappyPath {

        @Test
        @DisplayName("多天请假 → 提交成功，返回完整实体")
        void shouldSubmitMultiDayLeave() {
            // Given
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(eq(USER_ID), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(eq(USER_ID), eq(TYPE_ANNUAL), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            // When
            LeaveRequest result = service.submit(validDTO(), USER_ID);

            // Then — 返回值断言
            assertThat(result).isNotNull();
            assertThat(result.getUserId()).isEqualTo(USER_ID);
            assertThat(result.getLeaveTypeId()).isEqualTo(TYPE_ANNUAL);
            assertThat(result.getStartDate()).isEqualTo(D3);
            assertThat(result.getEndDate()).isEqualTo(D5);
            assertThat(result.getTotalDays()).isEqualByComparingTo("3");  // D3~D5 = 3天
            assertThat(result.getReason()).isEqualTo("个人事务处理");
            assertThat(result.getStatus()).isEqualTo(LeaveRequest.STATUS_PENDING);
            assertThat(result.getSubmittedAt()).isNotNull();

            // 单号格式校验
            assertThat(result.getRequestNo())
                    .startsWith("LV-" + TODAY.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")) + "-")
                    .hasSize(18);  // LV-YYYYMMDD-0001

            // 验证 Mapper 调用
            verify(leaveTypeMapper).selectById(TYPE_ANNUAL);
            verify(leaveRequestMapper).selectConflicting(eq(USER_ID), any(), any());
            verify(leaveBalanceMapper).selectByUserTypeYear(eq(USER_ID), eq(TYPE_ANNUAL), anyInt());
            verify(leaveRequestMapper).insertOne(any());
            verify(notificationMapper).insertOne(any());   // 已发通知给经理
        }

        @Test
        @DisplayName("当天请假 → 提交成功")
        void shouldAllowStartToday() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(TODAY);
            dto.setEndDate(TODAY.plusDays(1));

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result.getStatus()).isEqualTo(LeaveRequest.STATUS_PENDING);
        }

        @Test
        @DisplayName("带附件URL提交 → 附件信息正确保存")
        void shouldPreserveAttachmentUrl() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequestDTO dto = validDTO();
            dto.setAttachmentUrl("/uploads/sick_note.pdf");

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result.getAttachmentUrl()).isEqualTo("/uploads/sick_note.pdf");
        }

        @Test
        @DisplayName("允许超额的类型（病假）→ 跳过额度校验，不查 leave_balances")
        void shouldSkipBalanceCheckForOverdraftType() {
            LeaveType type = sickType();  // allowOverdraft=1
            when(leaveTypeMapper.selectById(TYPE_SICK)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequestDTO dto = validDTO();
            dto.setLeaveTypeId(TYPE_SICK);

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result).isNotNull();

            // 允许超额 → 不应查额度表
            verify(leaveBalanceMapper, never()).selectByUserTypeYear(any(), any(), anyInt());
        }

        @Test
        @DisplayName("首次请假（无额度记录）→ 自动初始化额度后提交成功")
        void shouldAutoInitBalanceOnFirstLeave() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            // 无额度记录 → 返回 null，触发自动初始化
            when(leaveBalanceMapper.selectByUserTypeYear(eq(USER_ID), eq(TYPE_ANNUAL), anyInt()))
                    .thenReturn(null);
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequest result = service.submit(validDTO(), USER_ID);
            assertThat(result).isNotNull();

            // 验证自动创建额度记录（totalDays=类型默认5.0, usedDays=0）
            ArgumentCaptor<LeaveBalance> balanceCaptor = ArgumentCaptor.forClass(LeaveBalance.class);
            verify(leaveBalanceMapper).insertOne(balanceCaptor.capture());
            LeaveBalance created = balanceCaptor.getValue();
            assertThat(created.getUserId()).isEqualTo(USER_ID);
            assertThat(created.getLeaveTypeId()).isEqualTo(TYPE_ANNUAL);
            assertThat(created.getTotalDays()).isEqualByComparingTo("5.0");
            assertThat(created.getUsedDays()).isEqualByComparingTo("0");
        }
    }

    // ================================================================
    // 🔢 天数计算
    // ================================================================

    @Nested
    @DisplayName("🔢 天数计算")
    class DayCalculation {

        private void stubCommonMocks(LeaveType type) {
            when(leaveTypeMapper.selectById(type.getId())).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());
        }

        @Test
        @DisplayName("同一天上下午 → 全天 = 1.0 天")
        void shouldCalcFullDay() {
            stubCommonMocks(annualType());
            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(D3);
            dto.setEndDate(D3);          // 同一天
            dto.setStartPeriod(1);       // 上午
            dto.setEndPeriod(2);         // 下午

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result.getTotalDays()).isEqualByComparingTo("1");
        }

        @Test
        @DisplayName("同一天上午 → 半天 = 0.5 天")
        void shouldCalcHalfDayMorning() {
            stubCommonMocks(annualType());
            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(D3);
            dto.setEndDate(D3);
            dto.setStartPeriod(1);       // 上午
            dto.setEndPeriod(1);         // 上午

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result.getTotalDays()).isEqualByComparingTo("0.5");
        }

        @Test
        @DisplayName("同一天下午 → 半天 = 0.5 天")
        void shouldCalcHalfDayAfternoon() {
            stubCommonMocks(annualType());
            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(D3);
            dto.setEndDate(D3);
            dto.setStartPeriod(2);       // 下午
            dto.setEndPeriod(2);         // 下午

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result.getTotalDays()).isEqualByComparingTo("0.5");
        }

        @Test
        @DisplayName("D3下午 ~ D5上午 → 跨天减半 = 2.0 天")
        void shouldCalcCrossDayHalf() {
            stubCommonMocks(annualType());
            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(D3);
            dto.setEndDate(D5);               // D3~D5 = 3天完整
            dto.setStartPeriod(2);            // D3从下午开始 → -0.5
            dto.setEndPeriod(1);              // D5只到上午 → -0.5
            // 3 - 0.5 - 0.5 = 2.0

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result.getTotalDays()).isEqualByComparingTo("2.0");
        }

        @Test
        @DisplayName("跨多天（整周）→ 天数正确")
        void shouldCalcFullWeek() {
            stubCommonMocks(annualType());
            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(D3);
            dto.setEndDate(D3.plusDays(6));   // 7天

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result.getTotalDays()).isEqualByComparingTo("7");
        }
    }

    // ================================================================
    // ❌ 请假类型校验异常
    // ================================================================

    @Nested
    @DisplayName("❌ 请假类型校验")
    class TypeValidation {

        @Test
        @DisplayName("类型ID不存在 → 抛 BusinessException「请假类型无效」")
        void shouldRejectWhenTypeNotExists() {
            when(leaveTypeMapper.selectById(TYPE_NOT_EXISTS)).thenReturn(null);

            LeaveRequestDTO dto = validDTO();
            dto.setLeaveTypeId(TYPE_NOT_EXISTS);

            assertThatThrownBy(() -> service.submit(dto, USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("请假类型无效")
                    .extracting("code").isEqualTo(400);

            verify(leaveTypeMapper).selectById(TYPE_NOT_EXISTS);
            verifyNoMoreInteractions(leaveTypeMapper);
            verifyNoInteractions(leaveRequestMapper);
        }

        @Test
        @DisplayName("类型已禁用 → 抛 BusinessException「已禁用」")
        void shouldRejectWhenTypeDisabled() {
            LeaveType disabled = new LeaveType();
            disabled.setId(TYPE_DISABLED);
            disabled.setIsEnabled(0);           // 已禁用
            disabled.setAllowOverdraft(0);
            when(leaveTypeMapper.selectById(TYPE_DISABLED)).thenReturn(disabled);

            LeaveRequestDTO dto = validDTO();
            dto.setLeaveTypeId(TYPE_DISABLED);

            assertThatThrownBy(() -> service.submit(dto, USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("已禁用");

            verify(leaveRequestMapper, never()).insertOne(any());
        }
    }

    // ================================================================
    // ❌ 日期校验异常
    // ================================================================

    @Nested
    @DisplayName("❌ 日期校验")
    class DateValidation {

        @Test
        @DisplayName("结束日期 < 开始日期 → 抛 BusinessException(400)")
        void shouldRejectEndBeforeStart() {
            // 日期校验在查类型之后，但类型必须存在才能走到 validateDates()
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(annualType());

            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(D10);                    // 开始=10天后
            dto.setEndDate(D3);                       // 结束=3天后 ❌

            assertThatThrownBy(() -> service.submit(dto, USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("结束日期不能早于开始日期")
                    .extracting("code").isEqualTo(400);

            // 日期校验失败后不应继续调用后续 Mapper
            verify(leaveRequestMapper, never()).selectConflicting(any(), any(), any());
            verify(leaveRequestMapper, never()).insertOne(any());
        }

        @Test
        @DisplayName("开始日期早于今天 → 抛 BusinessException(400)")
        void shouldRejectStartBeforeToday() {
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(annualType());

            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(TODAY.minusDays(1));     // 昨天 ❌
            dto.setEndDate(D5);

            assertThatThrownBy(() -> service.submit(dto, USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("开始日期不能早于今天")
                    .extracting("code").isEqualTo(400);

            verify(leaveRequestMapper, never()).insertOne(any());
        }

        @Test
        @DisplayName("开始日期 == 今天 → 应通过（边界值合法）")
        void shouldAllowStartTodayBoundary() {
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(annualType());
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(TODAY);                  // 今天 ✅ 边界值
            dto.setEndDate(TODAY.plusDays(2));

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("开始日期 == 结束日期（同一天）→ 应通过")
        void shouldAllowSameDay() {
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(annualType());
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(D5);
            dto.setEndDate(D5);                       // 同一天 ✅

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result.getStartDate()).isEqualTo(result.getEndDate());
        }
    }

    // ================================================================
    // ❌ 日期冲突
    // ================================================================

    @Nested
    @DisplayName("❌ 日期冲突")
    class DateConflict {

        @Test
        @DisplayName("与 PENDING 状态的申请重叠 → 抛 BusinessException(409)")
        void shouldRejectWhenPendingConflict() {
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(annualType());

            LeaveRequest conflict = new LeaveRequest();
            conflict.setId(100L);
            conflict.setStartDate(D2);
            conflict.setEndDate(D4);            // 与 D3~D5 重叠
            conflict.setStatus(LeaveRequest.STATUS_PENDING);
            when(leaveRequestMapper.selectConflicting(eq(USER_ID), any(), any()))
                    .thenReturn(List.of(conflict));

            assertThatThrownBy(() -> service.submit(validDTO(), USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> {
                        assertThat(((BusinessException) e).getCode()).isEqualTo(409);
                        assertThat(e.getMessage()).contains("pending");
                    });

            verify(leaveRequestMapper, never()).insertOne(any());
        }

        @Test
        @DisplayName("与 APPROVED 状态的申请重叠 → 抛 BusinessException(409)")
        void shouldRejectWhenApprovedConflict() {
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(annualType());

            LeaveRequest conflict = new LeaveRequest();
            conflict.setId(200L);
            conflict.setStartDate(D4);
            conflict.setEndDate(D6);
            conflict.setStatus(LeaveRequest.STATUS_APPROVED);  // 已通过
            when(leaveRequestMapper.selectConflicting(eq(USER_ID), any(), any()))
                    .thenReturn(List.of(conflict));

            assertThatThrownBy(() -> service.submit(validDTO(), USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> {
                        assertThat(((BusinessException) e).getCode()).isEqualTo(409);
                        assertThat(e.getMessage()).contains("approved");
                    });
        }

        @Test
        @DisplayName("无重叠日期 → 应正常提交")
        void shouldAllowWhenNoOverlap() {
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(annualType());
            when(leaveRequestMapper.selectConflicting(eq(USER_ID), any(), any()))
                    .thenReturn(Collections.emptyList());   // 无冲突
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequest result = service.submit(validDTO(), USER_ID);
            assertThat(result).isNotNull();
        }
    }

    // ================================================================
    // ❌ 额度校验
    // ================================================================

    @Nested
    @DisplayName("❌ 额度校验")
    class BalanceCheck {

        @Test
        @DisplayName("剩余额度不足 → 抛 BusinessException「额度不足」")
        void shouldRejectWhenBalanceInsufficient() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());

            LeaveBalance tight = new LeaveBalance();
            tight.setTotalDays(new BigDecimal("3.0"));
            tight.setUsedDays(new BigDecimal("2.5"));   // 剩 0.5 天，需 3 天
            when(leaveBalanceMapper.selectByUserTypeYear(eq(USER_ID), eq(TYPE_ANNUAL), anyInt()))
                    .thenReturn(tight);

            assertThatThrownBy(() -> service.submit(validDTO(), USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("额度不足")
                    .hasMessageContaining("3")          // 需要3天
                    .hasMessageContaining("0.5");       // 剩余0.5天

            verify(leaveRequestMapper, never()).insertOne(any());
        }

        @Test
        @DisplayName("额度刚好够 → 应提交成功")
        void shouldAllowWhenBalanceExactlyEnough() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());

            LeaveBalance exact = new LeaveBalance();
            exact.setTotalDays(new BigDecimal("4.0"));
            exact.setUsedDays(new BigDecimal("1.0"));   // 剩 3.0 天，需 3.0 天
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(exact);
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequest result = service.submit(validDTO(), USER_ID);
            assertThat(result).isNotNull();
        }
    }

    // ================================================================
    // 🔍 实体构建正确性（ArgumentCaptor）
    // ================================================================

    @Nested
    @DisplayName("🔍 实体构建校验")
    class EntityConstruction {

        @Test
        @DisplayName("传给 Mapper.insertOne() 的实体各字段正确")
        void shouldConstructEntityWithAllFields() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            service.submit(validDTO(), USER_ID);

            ArgumentCaptor<LeaveRequest> captor = ArgumentCaptor.forClass(LeaveRequest.class);
            verify(leaveRequestMapper).insertOne(captor.capture());
            LeaveRequest entity = captor.getValue();

            assertThat(entity.getUserId()).isEqualTo(USER_ID);
            assertThat(entity.getLeaveTypeId()).isEqualTo(TYPE_ANNUAL);
            assertThat(entity.getStartDate()).isEqualTo(D3);
            assertThat(entity.getEndDate()).isEqualTo(D5);
            assertThat(entity.getStartPeriod()).isEqualTo(1);
            assertThat(entity.getEndPeriod()).isEqualTo(2);
            assertThat(entity.getTotalDays()).isEqualByComparingTo("3");
            assertThat(entity.getReason()).isEqualTo("个人事务处理");
            assertThat(entity.getStatus()).isEqualTo(LeaveRequest.STATUS_PENDING);
            assertThat(entity.getSubmittedAt()).isNotNull();
            assertThat(entity.getRequestNo())
                    .startsWith("LV-" + TODAY.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")))
                    .hasSize(18);                                   // LV-YYYYMMDD-XXXX
        }

        @Test
        @DisplayName("单号格式 LV-YYYYMMDD-XXXX")
        void shouldGenerateCorrectRequestNoFormat() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequest result = service.submit(validDTO(), USER_ID);

            String datePattern = TODAY.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
            assertThat(result.getRequestNo())
                    .startsWith("LV-" + datePattern + "-")
                    .hasSize(18);                                     // LV-YYYYMMDD-XXXX
        }
    }

    // ================================================================
    // 🔔 通知发送
    // ================================================================

    @Nested
    @DisplayName("🔔 通知发送")
    class NotificationSent {

        @Test
        @DisplayName("有直属经理 → 发送审批通知")
        void shouldSendNotificationWhenManagerExists() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            service.submit(validDTO(), USER_ID);

            ArgumentCaptor<com.example.attendance.entity.Notification> captor =
                    ArgumentCaptor.forClass(com.example.attendance.entity.Notification.class);
            verify(notificationMapper).insertOne(captor.capture());

            com.example.attendance.entity.Notification n = captor.getValue();
            assertThat(n.getUserId()).isEqualTo(MANAGER_ID);          // 发给经理
            assertThat(n.getType()).isEqualTo("approval_request");
            assertThat(n.getTitle()).contains("待审批");
            assertThat(n.getContent()).contains("张三");               // 申请人姓名
            assertThat(n.getRelatedType()).isEqualTo("leave_request");
        }

        @Test
        @DisplayName("无直属经理 → 不发送通知，也不抛异常")
        void shouldNotFailWhenNoManager() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);

            // 申请人没有直属经理
            User noManager = new User();
            noManager.setId(USER_ID);
            noManager.setRealName("李四");
            noManager.setManagerId(null);
            when(userMapper.selectById(USER_ID)).thenReturn(noManager);

            LeaveRequest result = service.submit(validDTO(), USER_ID);
            assertThat(result).isNotNull();

            // 没有发通知
            verify(notificationMapper, never()).insertOne(any());
        }

        @Test
        @DisplayName("经理在数据库中不存在 → 不发通知，不抛异常")
        void shouldNotFailWhenManagerNotFound() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(null);  // 经理不存在

            LeaveRequest result = service.submit(validDTO(), USER_ID);
            assertThat(result).isNotNull();

            verify(notificationMapper, never()).insertOne(any());
        }
    }

    // ================================================================
    // 🔀 边界与组合场景
    // ================================================================

    @Nested
    @DisplayName("🔀 边界与组合")
    class EdgeCases {

        @Test
        @DisplayName("事由 500 字（上限）→ 正常提交")
        void shouldAcceptMaxReasonLength() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            LeaveRequestDTO dto = validDTO();
            dto.setReason("测".repeat(500));

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result.getReason()).hasSize(500);
        }

        @Test
        @DisplayName("跨月日期 → 正常提交")
        void shouldAllowCrossMonth() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            // 跨月底
            LocalDate lastDay = LocalDate.of(TODAY.getYear(), TODAY.getMonth(), TODAY.lengthOfMonth());
            LeaveRequestDTO dto = validDTO();
            dto.setStartDate(lastDay.minusDays(1));
            dto.setEndDate(lastDay.plusDays(1));  // 跨到次月

            LeaveRequest result = service.submit(dto, USER_ID);
            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("多次校验全部通过后 insert 才被调用（顺序验证）")
        void shouldCallMethodsInCorrectOrder() {
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            service.submit(validDTO(), USER_ID);

            // 验证 Mapper 调用顺序
            org.mockito.InOrder order = inOrder(leaveTypeMapper, leaveRequestMapper, leaveBalanceMapper);
            order.verify(leaveTypeMapper).selectById(TYPE_ANNUAL);                     // 1. 查类型
            order.verify(leaveRequestMapper).selectConflicting(any(), any(), any());    // 2. 查冲突
            order.verify(leaveBalanceMapper).selectByUserTypeYear(any(), any(), anyInt()); // 3. 查额度
            order.verify(leaveRequestMapper).insertOne(any());                             // 4. 插入
        }
    }

    // ================================================================
    // ❌ 数据库写入失败
    // ================================================================

    @Nested
    @DisplayName("❌ 持久化失败")
    class PersistenceFailure {

        @Test
        @DisplayName("insert 返回 0 → 不抛异常（MyBatis-Plus 默认会抛 RuntimeException）")
        void shouldNotThrowWhenInsertReturnsZero() {
            // 注：MyBatis-Plus insert() 默认行为：
            // 返回 affected rows；返回 0 不会自动抛异常，
            // 但表示写入失败。当前实现只用 rows==1 检查。
            // 实际上 BaseMapper.insertOne() 内部会设置主键。
            LeaveType type = annualType();
            when(leaveTypeMapper.selectById(TYPE_ANNUAL)).thenReturn(type);
            when(leaveRequestMapper.selectConflicting(any(), any(), any()))
                    .thenReturn(Collections.emptyList());
            when(leaveBalanceMapper.selectByUserTypeYear(any(), any(), anyInt()))
                    .thenReturn(sufficientBalance());
            when(leaveRequestMapper.insertOne(any())).thenReturn(0);   // 写入失败
            when(userMapper.selectById(USER_ID)).thenReturn(applicant());
            when(userMapper.selectById(MANAGER_ID)).thenReturn(manager());

            // 当前实现不检查 insert 返回行数，所以不会抛异常
            LeaveRequest result = service.submit(validDTO(), USER_ID);
            assertThat(result).isNotNull();
            // 这是当前实现的行为：不检查 rows，insert 内部设置主键
        }
    }
}
