package com.example.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.BusinessException;
import com.example.attendance.dto.LeaveRequestDTO;
import com.example.attendance.entity.*;
import com.example.attendance.mapper.*;
import com.example.attendance.service.LeaveRequestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeaveRequestServiceImpl implements LeaveRequestService {

    private final LeaveRequestMapper leaveRequestMapper;
    private final LeaveTypeMapper leaveTypeMapper;
    private final LeaveBalanceMapper leaveBalanceMapper;
    private final UserMapper userMapper;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional
    public LeaveRequest submit(LeaveRequestDTO dto, Long userId) {
        // 1. 校验请假类型
        LeaveType leaveType = leaveTypeMapper.selectById(dto.getLeaveTypeId());
        if (leaveType == null || leaveType.getIsEnabled() == 0) {
            throw BusinessException.badRequest("请假类型无效或已禁用");
        }

        // 2. 校验日期
        validateDates(dto.getStartDate(), dto.getEndDate());

        // 3. 计算天数
        BigDecimal totalDays = calcDays(dto.getStartDate(), dto.getEndDate(),
                dto.getStartPeriod(), dto.getEndPeriod());

        // 4. 校验日期冲突
        checkConflict(userId, dto.getStartDate(), dto.getEndDate());

        // 5. 校验额度（不允许超额类型才校验）
        if (leaveType.getAllowOverdraft() == 0) {
            checkBalance(userId, dto.getLeaveTypeId(), totalDays);
        }

        // 6. 生成单号
        String requestNo = generateRequestNo("LV");

        // 7. 构建实体
        LeaveRequest entity = new LeaveRequest();
        entity.setRequestNo(requestNo);
        entity.setUserId(userId);
        entity.setLeaveTypeId(dto.getLeaveTypeId());
        entity.setStartDate(dto.getStartDate());
        entity.setEndDate(dto.getEndDate());
        entity.setStartPeriod(dto.getStartPeriod());
        entity.setEndPeriod(dto.getEndPeriod());
        entity.setTotalDays(totalDays);
        entity.setReason(dto.getReason());
        entity.setAttachmentUrl(dto.getAttachmentUrl());
        entity.setStatus(LeaveRequest.STATUS_PENDING);
        entity.setSubmittedAt(LocalDateTime.now());

        leaveRequestMapper.insertOne(entity);

        // 8. 发送通知给直属经理
        sendApprovalNotification(entity);

        log.info("请假申请提交成功: requestNo={}, userId={}, days={}", requestNo, userId, totalDays);
        return entity;
    }

    @Override
    @Transactional
    public void withdraw(Long id, Long userId) {
        LeaveRequest entity = leaveRequestMapper.selectById(id);
        if (entity == null) {
            throw BusinessException.notFound("申请记录不存在");
        }
        if (!entity.getUserId().equals(userId)) {
            throw BusinessException.badRequest("只能撤回自己的申请");
        }
        if (!LeaveRequest.STATUS_PENDING.equals(entity.getStatus())) {
            throw BusinessException.badRequest("只有待审批的申请才能撤回");
        }

        entity.setStatus(LeaveRequest.STATUS_WITHDRAWN);
        entity.setWithdrawnAt(LocalDateTime.now());
        leaveRequestMapper.updateOne(entity);
        log.info("请假申请已撤回: id={}", id);
    }

    @Override
    public LeaveRequest getById(Long id) {
        LeaveRequest entity = leaveRequestMapper.selectById(id);
        if (entity == null) {
            throw BusinessException.notFound("申请记录不存在");
        }
        return entity;
    }

    @Override
    public Page<LeaveRequest> listByUser(Long userId, int pageNum, int pageSize, String status) {
        LambdaQueryWrapper<LeaveRequest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LeaveRequest::getUserId, userId);
        if (status != null && !status.isBlank()) {
            wrapper.eq(LeaveRequest::getStatus, status);
        }
        wrapper.orderByDesc(LeaveRequest::getCreatedAt);
        return leaveRequestMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public Page<LeaveRequest> listPending(Long managerId, int pageNum, int pageSize) {
        // 查下属用户ID列表
        List<User> subordinates = userMapper.selectByManagerId(managerId);
        if (subordinates.isEmpty()) {
            return new Page<>(pageNum, pageSize);
        }

        List<Long> subordinateIds = subordinates.stream().map(User::getId).toList();
        LambdaQueryWrapper<LeaveRequest> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(LeaveRequest::getUserId, subordinateIds)
               .eq(LeaveRequest::getStatus, LeaveRequest.STATUS_PENDING)
               .orderByAsc(LeaveRequest::getCreatedAt);
        return leaveRequestMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public Page<LeaveRequest> listAllPending(int pageNum, int pageSize) {
        LambdaQueryWrapper<LeaveRequest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LeaveRequest::getStatus, LeaveRequest.STATUS_PENDING)
               .orderByAsc(LeaveRequest::getCreatedAt);
        return leaveRequestMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public Map<String, Object> getBalance(Long userId, int year) {
        List<LeaveBalance> balances = leaveBalanceMapper.selectByUserAndYear(userId, year);
        List<Map<String, Object>> list = new ArrayList<>();
        for (LeaveBalance b : balances) {
            LeaveType lt = leaveTypeMapper.selectById(b.getLeaveTypeId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("leaveTypeId", b.getLeaveTypeId());
            item.put("leaveTypeName", lt != null ? lt.getName() : "未知");
            item.put("totalDays", b.getTotalDays());
            item.put("usedDays", b.getUsedDays());
            item.put("remainingDays", b.getTotalDays().subtract(b.getUsedDays()));
            list.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", userId);
        result.put("year", year);
        result.put("balances", list);
        return result;
    }

    // ==================== 私有方法 ====================

    private void validateDates(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw BusinessException.badRequest("结束日期不能早于开始日期");
        }
        if (start.isBefore(LocalDate.now())) {
            throw BusinessException.badRequest("开始日期不能早于今天");
        }
    }

    private BigDecimal calcDays(LocalDate start, LocalDate end, int startPeriod, int endPeriod) {
        long fullDays = ChronoUnit.DAYS.between(start, end);
        if (fullDays == 0) {
            return startPeriod == endPeriod ? new BigDecimal("0.5") : BigDecimal.ONE;
        }
        BigDecimal days = new BigDecimal(fullDays + 1);
        if (startPeriod == 2) days = days.subtract(new BigDecimal("0.5"));
        if (endPeriod == 1) days = days.subtract(new BigDecimal("0.5"));
        return days;
    }

    private void checkConflict(Long userId, LocalDate start, LocalDate end) {
        List<LeaveRequest> conflicts = leaveRequestMapper.selectConflicting(userId, start, end);
        if (!conflicts.isEmpty()) {
            LeaveRequest first = conflicts.get(0);
            throw new BusinessException(409,
                    String.format("所选日期范围内已有申请（%s ~ %s，状态: %s）",
                            first.getStartDate(), first.getEndDate(), first.getStatus()));
        }
    }

    private void checkBalance(Long userId, Long leaveTypeId, BigDecimal needDays) {
        int year = LocalDate.now().getYear();
        LeaveBalance balance = leaveBalanceMapper.selectByUserTypeYear(userId, leaveTypeId, year);
        if (balance == null) {
            // 首次使用，自动初始化额度
            LeaveType lt = leaveTypeMapper.selectById(leaveTypeId);
            balance = new LeaveBalance();
            balance.setUserId(userId);
            balance.setLeaveTypeId(leaveTypeId);
            balance.setYear(year);
            balance.setTotalDays(lt.getDefaultDays());
            balance.setUsedDays(BigDecimal.ZERO);
            leaveBalanceMapper.insertOne(balance);
        }
        BigDecimal remaining = balance.getTotalDays().subtract(balance.getUsedDays());
        if (remaining.compareTo(needDays) < 0) {
            throw BusinessException.badRequest(
                    String.format("额度不足：需要 %s 天，剩余 %s 天", needDays, remaining));
        }
    }

    private String generateRequestNo(String prefix) {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return prefix + "-" + datePart + "-" + String.format("%04d", System.currentTimeMillis() % 10000);
    }

    private void sendApprovalNotification(LeaveRequest entity) {
        User applicant = userMapper.selectById(entity.getUserId());
        User manager = null;
        if (applicant != null && applicant.getManagerId() != null) {
            manager = userMapper.selectById(applicant.getManagerId());
        }
        if (manager != null) {
            Notification notif = new Notification();
            notif.setUserId(manager.getId());
            notif.setType(Notification.TYPE_APPROVAL_REQUEST);
            notif.setTitle("新的请假申请待审批");
            notif.setContent(String.format("%s 提交了请假申请（%s ~ %s），请审批",
                    applicant.getRealName(), entity.getStartDate(), entity.getEndDate()));
            notif.setRelatedType("leave_request");
            notif.setRelatedId(entity.getId());
            notificationMapper.insertOne(notif);
        }
    }
}
