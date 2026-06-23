package com.example.attendance.service;

import com.example.attendance.entity.AttendanceRecord;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface AttendanceService {
    /** 手动打卡（带定位） */
    Map<String, Object> clock(Long userId, java.math.BigDecimal lat, java.math.BigDecimal lng, String address);

    /** 今日打卡状态 */
    Map<String, Object> getTodayStatus(Long userId);

    /** 生成指定日期的考勤记录（定时任务调用） */
    int generateDailyAttendance(LocalDate date);

    /** 获取用户考勤日历 */
    List<AttendanceRecord> getCalendar(Long userId, int year, int month);

    /** 获取用户月度汇总 */
    Map<String, Object> getMonthlySummary(Long userId, int year, int month);

    /** 获取团队日视图 */
    List<Map<String, Object>> getTeamDailyView(Long managerId, LocalDate date);

    /** 获取团队月视图 */
    List<Map<String, Object>> getTeamMonthlyView(Long managerId, int year, int month);

    /** 生成月报（定时任务调用） */
    int generateMonthlyReport(int year, int month);

    /** 生成年报（定时任务调用） */
    int generateYearlyReport(int year);

    /** 检测考勤异常（定时任务调用） */
    int detectAnomalies(LocalDate date);
}
