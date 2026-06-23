package com.example.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.BusinessException;
import com.example.attendance.entity.*;
import com.example.attendance.mapper.*;
import com.example.attendance.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SystemConfigServiceImpl implements SystemConfigService {

    private final SystemConfigMapper systemConfigMapper;
    private final LeaveTypeMapper leaveTypeMapper;
    private final HolidayMapper holidayMapper;
    private final DepartmentMapper departmentMapper;
    private final RoleMapper roleMapper;
    private final AttendanceAnomalyMapper anomalyMapper;
    private final AuditLogMapper auditLogMapper;
    private final AttendanceStatMapper statMapper;
    private final UserMapper userMapper;
    private final AttendanceRecordMapper recordMapper;

    @Override
    public SystemConfig getConfig(String key) {
        LambdaQueryWrapper<SystemConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SystemConfig::getConfigKey, key);
        SystemConfig config = systemConfigMapper.selectOne(wrapper);
        if (config == null) throw BusinessException.notFound("配置项不存在: " + key);
        return config;
    }

    @Override
    @Transactional
    public SystemConfig updateConfig(String key, String value) {
        LambdaQueryWrapper<SystemConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SystemConfig::getConfigKey, key);
        SystemConfig config = systemConfigMapper.selectOne(wrapper);
        if (config == null) {
            config = new SystemConfig();
            config.setConfigKey(key);
            config.setConfigValue(value);
            config.setConfigType("string");
            systemConfigMapper.insertOne(config);
        } else {
            config.setConfigValue(value);
            systemConfigMapper.updateOne(config);
        }
        return config;
    }

    @Override
    public List<SystemConfig> listConfigs() {
        return systemConfigMapper.selectList(null);
    }

    @Override
    public List<LeaveType> listLeaveTypes() {
        return leaveTypeMapper.selectList(
                new LambdaQueryWrapper<LeaveType>().orderByAsc(LeaveType::getSortOrder));
    }

    @Override
    @Transactional
    public LeaveType createLeaveType(LeaveType leaveType) {
        leaveTypeMapper.insertOne(leaveType);
        log.info("新增请假类型: {}", leaveType.getName());
        return leaveType;
    }

    @Override
    @Transactional
    public LeaveType updateLeaveType(Long id, LeaveType dto) {
        LeaveType existing = leaveTypeMapper.selectById(id);
        if (existing == null) throw BusinessException.notFound("请假类型不存在");
        existing.setName(dto.getName());
        existing.setDefaultDays(dto.getDefaultDays());
        existing.setIsEnabled(dto.getIsEnabled());
        existing.setAllowOverdraft(dto.getAllowOverdraft());
        existing.setRequireAttachment(dto.getRequireAttachment());
        existing.setApprovalLevel(dto.getApprovalLevel());
        existing.setSortOrder(dto.getSortOrder());
        existing.setDescription(dto.getDescription());
        leaveTypeMapper.updateOne(existing);
        return existing;
    }

    @Override
    public List<Holiday> listHolidays(int year) {
        LambdaQueryWrapper<Holiday> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Holiday::getYear, year).orderByAsc(Holiday::getHolidayDate);
        return holidayMapper.selectList(wrapper);
    }

    @Override
    @Transactional
    public Holiday createHoliday(Holiday holiday) {
        holidayMapper.insertOne(holiday);
        return holiday;
    }

    @Override
    @Transactional
    public void deleteHoliday(Long id) {
        holidayMapper.deleteById(id);
    }

    @Override
    public List<Department> listDepartments() {
        return departmentMapper.selectList(
                new LambdaQueryWrapper<Department>().orderByAsc(Department::getSortOrder));
    }

    @Override
    @Transactional
    public Department createDepartment(Department dept) {
        departmentMapper.insertOne(dept);
        return dept;
    }

    @Override
    @Transactional
    public Department updateDepartment(Long id, Department dto) {
        Department existing = departmentMapper.selectById(id);
        if (existing == null) throw BusinessException.notFound("部门不存在");
        existing.setName(dto.getName());
        existing.setParentId(dto.getParentId());
        existing.setManagerId(dto.getManagerId());
        existing.setSortOrder(dto.getSortOrder());
        departmentMapper.updateOne(existing);
        return existing;
    }

    @Override
    public List<Role> listRoles() {
        return roleMapper.selectList(null);
    }

    @Override
    public Page<AttendanceAnomaly> listAnomalies(int pageNum, int pageSize, String status) {
        LambdaQueryWrapper<AttendanceAnomaly> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(AttendanceAnomaly::getStatus, status);
        }
        wrapper.orderByDesc(AttendanceAnomaly::getCreatedAt);
        return anomalyMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    @Transactional
    public void handleAnomaly(Long id, String status, String comment, Long handlerId) {
        AttendanceAnomaly anomaly = anomalyMapper.selectById(id);
        if (anomaly == null) throw BusinessException.notFound("异常记录不存在");
        anomaly.setStatus(status);
        anomaly.setHandledBy(handlerId);
        anomaly.setHandledAt(LocalDateTime.now());
        anomaly.setHandleComment(comment);
        anomalyMapper.updateOne(anomaly);
        log.info("考勤异常处理完成: id={}, status={}", id, status);
    }

    @Override
    public Page<AuditLog> listAuditLogs(int pageNum, int pageSize, Long userId, String action) {
        LambdaQueryWrapper<AuditLog> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) wrapper.eq(AuditLog::getUserId, userId);
        if (action != null && !action.isBlank()) wrapper.eq(AuditLog::getAction, action);
        wrapper.orderByDesc(AuditLog::getCreatedAt);
        return auditLogMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public Page<AttendanceStat> getCompanyReport(String periodType, String periodValue, int pageNum, int pageSize) {
        LambdaQueryWrapper<AttendanceStat> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AttendanceStat::getPeriodType, periodType);
        if (periodValue != null && !periodValue.isBlank()) {
            wrapper.eq(AttendanceStat::getPeriodValue, periodValue);
        }
        wrapper.orderByDesc(AttendanceStat::getAttendanceRate);
        return statMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public List<User> getAllActiveUsers() {
        return userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getStatus, 1));
    }

    @Override
    public java.util.Map<String, Object> getUserStats(Long userId, int year, int month) {
        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        try {
            List<AttendanceRecord> records = recordMapper.selectByUserDateRange(
                    userId, java.time.LocalDate.of(year, month, 1),
                    java.time.LocalDate.of(year, month, java.time.YearMonth.of(year, month).lengthOfMonth()));
            int present = 0, late = 0, early = 0, absent = 0;
            for (AttendanceRecord r : records) {
                switch (r.getStatus()) {
                    case AttendanceRecord.STATUS_PRESENT -> present++;
                    case AttendanceRecord.STATUS_LATE, AttendanceRecord.STATUS_LATE_EARLY -> { present++; late++; }
                    case AttendanceRecord.STATUS_EARLY -> { present++; early++; }
                    case AttendanceRecord.STATUS_ABSENT -> absent++;
                }
            }
            int total = records.size();
            result.put("totalDays", total);
            result.put("presentDays", present);
            result.put("lateCount", late);
            result.put("earlyCount", early);
            result.put("absentDays", absent);
            result.put("rate", total > 0 ? new java.math.BigDecimal(present)
                    .multiply(new java.math.BigDecimal("100"))
                    .divide(new java.math.BigDecimal(total), 1, java.math.RoundingMode.HALF_UP) + "%" : "—");
        } catch (Exception e) { /* ignore */ }
        return result;
    }
}
