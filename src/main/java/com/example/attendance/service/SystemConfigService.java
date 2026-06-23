package com.example.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.entity.*;

import java.util.List;
import java.util.Map;

public interface SystemConfigService {
    // 系统配置
    SystemConfig getConfig(String key);
    SystemConfig updateConfig(String key, String value);
    List<SystemConfig> listConfigs();

    // 请假类型管理
    List<LeaveType> listLeaveTypes();
    LeaveType createLeaveType(LeaveType leaveType);
    LeaveType updateLeaveType(Long id, LeaveType leaveType);

    // 节假日管理
    List<Holiday> listHolidays(int year);
    Holiday createHoliday(Holiday holiday);
    void deleteHoliday(Long id);

    // 部门管理
    List<Department> listDepartments();
    Department createDepartment(Department dept);
    Department updateDepartment(Long id, Department dept);

    // 角色管理
    List<Role> listRoles();

    // 考勤异常处理
    Page<AttendanceAnomaly> listAnomalies(int page, int size, String status);
    void handleAnomaly(Long id, String status, String comment, Long handlerId);

    // 审计日志
    Page<AuditLog> listAuditLogs(int page, int size, Long userId, String action);

    // 公司报表
    Page<AttendanceStat> getCompanyReport(String periodType, String periodValue, int page, int size);

    // Excel 导出
    List<User> getAllActiveUsers();
    Map<String, Object> getUserStats(Long userId, int year, int month);
}
