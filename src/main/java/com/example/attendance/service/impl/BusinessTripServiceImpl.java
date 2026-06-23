package com.example.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.BusinessException;
import com.example.attendance.dto.BusinessTripDTO;
import com.example.attendance.entity.*;
import com.example.attendance.mapper.BusinessTripMapper;
import com.example.attendance.mapper.NotificationMapper;
import com.example.attendance.mapper.UserMapper;
import com.example.attendance.service.BusinessTripService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BusinessTripServiceImpl implements BusinessTripService {

    private final BusinessTripMapper businessTripMapper;
    private final UserMapper userMapper;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional
    public BusinessTrip submit(BusinessTripDTO dto, Long userId) {
        // 校验日期
        if (dto.getEndDate().isBefore(dto.getStartDate())) {
            throw BusinessException.badRequest("结束日期不能早于开始日期");
        }
        if (dto.getStartDate().isBefore(LocalDate.now())) {
            throw BusinessException.badRequest("开始日期不能早于今天");
        }

        // 校验冲突
        List<BusinessTrip> conflicts = businessTripMapper.selectConflicting(
                userId, dto.getStartDate(), dto.getEndDate());
        if (!conflicts.isEmpty()) {
            throw new BusinessException(409, "所选日期范围内已有出差申请");
        }

        // 生成单号
        String requestNo = "BT-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + String.format("%04d", System.currentTimeMillis() % 10000);

        // 计算天数
        long days = ChronoUnit.DAYS.between(dto.getStartDate(), dto.getEndDate()) + 1;

        BusinessTrip entity = new BusinessTrip();
        entity.setRequestNo(requestNo);
        entity.setUserId(userId);
        entity.setDestination(dto.getDestination());
        entity.setStartDate(dto.getStartDate());
        entity.setEndDate(dto.getEndDate());
        entity.setTotalDays(new BigDecimal(days));
        entity.setReason(dto.getReason());
        entity.setEstimatedCost(dto.getEstimatedCost());
        entity.setCompanions(dto.getCompanions());
        entity.setStatus(BusinessTrip.STATUS_PENDING);
        entity.setSubmittedAt(LocalDateTime.now());

        businessTripMapper.insertOne(entity);

        // 通知经理
        User applicant = userMapper.selectById(userId);
        if (applicant != null && applicant.getManagerId() != null) {
            User manager = userMapper.selectById(applicant.getManagerId());
            if (manager != null) {
                Notification notif = new Notification();
                notif.setUserId(manager.getId());
                notif.setType(Notification.TYPE_APPROVAL_REQUEST);
                notif.setTitle("新的出差申请待审批");
                notif.setContent(String.format("%s 提交了出差申请（%s ~ %s，目的地：%s），请审批",
                        applicant.getRealName(), dto.getStartDate(), dto.getEndDate(), dto.getDestination()));
                notif.setRelatedType("business_trip");
                notif.setRelatedId(entity.getId());
                notificationMapper.insertOne(notif);
            }
        }

        log.info("出差申请提交成功: requestNo={}, userId={}", requestNo, userId);
        return entity;
    }

    @Override
    @Transactional
    public void withdraw(Long id, Long userId) {
        BusinessTrip entity = businessTripMapper.selectById(id);
        if (entity == null) throw BusinessException.notFound("申请记录不存在");
        if (!entity.getUserId().equals(userId)) throw BusinessException.badRequest("只能撤回自己的申请");
        if (!BusinessTrip.STATUS_PENDING.equals(entity.getStatus())) {
            throw BusinessException.badRequest("只有待审批的申请才能撤回");
        }
        entity.setStatus(BusinessTrip.STATUS_WITHDRAWN);
        entity.setWithdrawnAt(LocalDateTime.now());
        businessTripMapper.updateOne(entity);
    }

    @Override
    public BusinessTrip getById(Long id) {
        BusinessTrip entity = businessTripMapper.selectById(id);
        if (entity == null) throw BusinessException.notFound("申请记录不存在");
        return entity;
    }

    @Override
    public Page<BusinessTrip> listByUser(Long userId, int pageNum, int pageSize, String status) {
        LambdaQueryWrapper<BusinessTrip> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BusinessTrip::getUserId, userId);
        if (status != null && !status.isBlank()) {
            wrapper.eq(BusinessTrip::getStatus, status);
        }
        wrapper.orderByDesc(BusinessTrip::getCreatedAt);
        return businessTripMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public Page<BusinessTrip> listPending(Long managerId, int pageNum, int pageSize) {
        List<User> subordinates = userMapper.selectByManagerId(managerId);
        if (subordinates.isEmpty()) return new Page<>(pageNum, pageSize);

        List<Long> ids = subordinates.stream().map(User::getId).toList();
        LambdaQueryWrapper<BusinessTrip> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BusinessTrip::getUserId, ids)
               .eq(BusinessTrip::getStatus, BusinessTrip.STATUS_PENDING)
               .orderByAsc(BusinessTrip::getCreatedAt);
        return businessTripMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public Page<BusinessTrip> listAllPending(int pageNum, int pageSize) {
        LambdaQueryWrapper<BusinessTrip> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BusinessTrip::getStatus, BusinessTrip.STATUS_PENDING)
               .orderByAsc(BusinessTrip::getCreatedAt);
        return businessTripMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }
}
