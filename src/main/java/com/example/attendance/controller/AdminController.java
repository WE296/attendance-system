package com.example.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.Result;
import com.example.attendance.entity.*;
import com.example.attendance.service.SystemConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "系统管理", description = "系统配置、请假类型、节假日、部门、角色、异常处理、审计日志、公司报表")
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final SystemConfigService systemConfigService;

    // ==================== 系统配置 ====================

    @Operation(summary = "系统配置列表")
    @GetMapping("/configs")
    public Result<List<SystemConfig>> listConfigs() {
        return Result.ok(systemConfigService.listConfigs());
    }

    @Operation(summary = "更新系统配置")
    @PutMapping("/configs/{key}")
    public Result<SystemConfig> updateConfig(@PathVariable String key,
                                              @Parameter(description = "配置值") @RequestParam String value) {
        return Result.ok("配置已更新", systemConfigService.updateConfig(key, value));
    }

    // ==================== 请假类型 ====================

    @Operation(summary = "请假类型列表")
    @GetMapping("/leave-types")
    public Result<List<LeaveType>> listLeaveTypes() {
        return Result.ok(systemConfigService.listLeaveTypes());
    }

    @Operation(summary = "新增请假类型")
    @PostMapping("/leave-types")
    public Result<LeaveType> createLeaveType(@RequestBody LeaveType leaveType) {
        return Result.ok("新增成功", systemConfigService.createLeaveType(leaveType));
    }

    @Operation(summary = "编辑请假类型")
    @PutMapping("/leave-types/{id}")
    public Result<LeaveType> updateLeaveType(@PathVariable Long id, @RequestBody LeaveType leaveType) {
        return Result.ok("更新成功", systemConfigService.updateLeaveType(id, leaveType));
    }

    // ==================== 节假日 ====================

    @Operation(summary = "节假日列表")
    @GetMapping("/holidays")
    public Result<List<Holiday>> listHolidays(
            @Parameter(description = "年份") @RequestParam(defaultValue = "2026") int year) {
        return Result.ok(systemConfigService.listHolidays(year));
    }

    @Operation(summary = "新增节假日")
    @PostMapping("/holidays")
    public Result<Holiday> createHoliday(@RequestBody Holiday holiday) {
        return Result.ok("新增成功", systemConfigService.createHoliday(holiday));
    }

    @Operation(summary = "删除节假日")
    @DeleteMapping("/holidays/{id}")
    public Result<Void> deleteHoliday(@PathVariable Long id) {
        systemConfigService.deleteHoliday(id);
        return Result.ok("删除成功", null);
    }

    // ==================== 部门管理 ====================

    @Operation(summary = "部门列表")
    @GetMapping("/departments")
    public Result<List<Department>> listDepartments() {
        return Result.ok(systemConfigService.listDepartments());
    }

    @Operation(summary = "新增部门")
    @PostMapping("/departments")
    public Result<Department> createDepartment(@RequestBody Department dept) {
        return Result.ok("新增成功", systemConfigService.createDepartment(dept));
    }

    @Operation(summary = "编辑部门")
    @PutMapping("/departments/{id}")
    public Result<Department> updateDepartment(@PathVariable Long id, @RequestBody Department dept) {
        return Result.ok("更新成功", systemConfigService.updateDepartment(id, dept));
    }

    // ==================== 角色管理 ====================

    @Operation(summary = "角色列表")
    @GetMapping("/roles")
    public Result<List<Role>> listRoles() {
        return Result.ok(systemConfigService.listRoles());
    }

    // ==================== 考勤异常 ====================

    @Operation(summary = "考勤异常列表")
    @GetMapping("/anomalies")
    public Result<Page<AttendanceAnomaly>> listAnomalies(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "状态筛选") @RequestParam(required = false) String status) {
        return Result.ok(systemConfigService.listAnomalies(page, size, status));
    }

    @Operation(summary = "处理考勤异常")
    @PutMapping("/anomalies/{id}/handle")
    public Result<Void> handleAnomaly(
            @PathVariable Long id,
            @Parameter(description = "处理状态: confirmed/ignored") @RequestParam String status,
            @Parameter(description = "处理意见") @RequestParam(required = false) String comment,
            @RequestAttribute("userId") Long userId) {
        systemConfigService.handleAnomaly(id, status, comment, userId);
        return Result.ok("处理完成", null);
    }

    // ==================== 审计日志 ====================

    @Operation(summary = "审计日志查询")
    @GetMapping("/audit-logs")
    public Result<Page<AuditLog>> listAuditLogs(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "操作人ID") @RequestParam(required = false) Long userId,
            @Parameter(description = "操作类型") @RequestParam(required = false) String action) {
        return Result.ok(systemConfigService.listAuditLogs(page, size, userId, action));
    }

    // ==================== 公司报表 ====================

    @Operation(summary = "公司考勤报表")
    @GetMapping("/reports")
    public Result<Page<AttendanceStat>> getCompanyReport(
            @Parameter(description = "周期类型: monthly/yearly") @RequestParam String periodType,
            @Parameter(description = "周期值: YYYY-MM 或 YYYY") @RequestParam(required = false) String periodValue,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") int size) {
        return Result.ok(systemConfigService.getCompanyReport(periodType, periodValue, page, size));
    }

    // ==================== Excel 导出 ====================

    @Operation(summary = "导出考勤报表 Excel")
    @GetMapping("/export/attendance")
    public void exportAttendance(
            @Parameter(description = "年份") @RequestParam int year,
            @Parameter(description = "月份") @RequestParam int month,
            jakarta.servlet.http.HttpServletResponse response) throws Exception {
        response.setContentType("application/vnd.ms-excel");
        response.setCharacterEncoding("UTF-8");
        String fileName = java.net.URLEncoder.encode("考勤报表_" + year + "年" + month + "月", "UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        java.util.List<com.example.attendance.entity.User> users =
                systemConfigService.getAllActiveUsers();
        java.util.List<java.util.List<String>> data = new java.util.ArrayList<>();
        data.add(java.util.List.of("姓名", "工号", "部门", "应出勤", "实际出勤", "迟到", "早退", "缺勤", "出勤率"));

        for (com.example.attendance.entity.User u : users) {
            var stats = systemConfigService.getUserStats(u.getId(), year, month);
            data.add(java.util.List.of(
                    u.getRealName(),
                    u.getEmployeeNo() != null ? u.getEmployeeNo() : "",
                    stats.getOrDefault("rate", "—").toString().contains("%") ? "" : "",
                    stats.getOrDefault("totalDays", "0").toString(),
                    stats.getOrDefault("presentDays", "0").toString(),
                    stats.getOrDefault("lateCount", "0").toString(),
                    stats.getOrDefault("earlyCount", "0").toString(),
                    stats.getOrDefault("absentDays", "0").toString(),
                    stats.getOrDefault("rate", "—").toString()
            ));
        }
        com.alibaba.excel.EasyExcel.write(response.getOutputStream())
                .sheet("考勤报表").doWrite(data);
    }

    @Operation(summary = "导出用户列表 Excel")
    @GetMapping("/export/users")
    public void exportUsers(jakarta.servlet.http.HttpServletResponse response) throws Exception {
        response.setContentType("application/vnd.ms-excel");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=用户列表.xlsx");

        java.util.List<com.example.attendance.entity.User> users =
                systemConfigService.getAllActiveUsers();
        java.util.List<java.util.List<String>> data = new java.util.ArrayList<>();
        data.add(java.util.List.of("ID", "用户名", "姓名", "工号", "角色", "部门", "状态"));

        for (com.example.attendance.entity.User u : users) {
            data.add(java.util.List.of(
                    u.getId().toString(), u.getUsername(), u.getRealName(),
                    u.getEmployeeNo() != null ? u.getEmployeeNo() : "",
                    u.getRoleId() != null ? u.getRoleId().toString() : "",
                    u.getDepartmentId() != null ? u.getDepartmentId().toString() : "",
                    u.getStatus() == 1 ? "在职" : u.getStatus() == 2 ? "冻结" : "离职"
            ));
        }
        com.alibaba.excel.EasyExcel.write(response.getOutputStream())
                .sheet("用户列表").doWrite(data);
    }
}
