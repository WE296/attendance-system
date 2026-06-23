package com.example.attendance.controller;

import com.example.attendance.common.Result;
import com.example.attendance.entity.AttendanceRecord;
import com.example.attendance.service.AttendanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Tag(name = "考勤查询", description = "打卡、个人考勤日历、月度汇总、团队考勤视图")
@RestController
@RequestMapping("/attendances")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @Operation(summary = "手动打卡（带定位）")
    @PostMapping("/clock")
    public Result<Map<String, Object>> clock(
            @RequestAttribute("userId") Long userId,
            @Parameter(description = "纬度") @RequestParam(required = false) java.math.BigDecimal lat,
            @Parameter(description = "经度") @RequestParam(required = false) java.math.BigDecimal lng,
            @Parameter(description = "地址") @RequestParam(required = false) String address) {
        Map<String, Object> result = attendanceService.clock(userId, lat, lng, address);
        return Result.ok("打卡成功", result);
    }

    @Operation(summary = "今日打卡状态")
    @GetMapping("/today")
    public Result<Map<String, Object>> todayStatus(@RequestAttribute("userId") Long userId) {
        return Result.ok(attendanceService.getTodayStatus(userId));
    }

    @Operation(summary = "个人考勤日历")
    @GetMapping("/calendar")
    public Result<List<AttendanceRecord>> calendar(
            @RequestAttribute("userId") Long userId,
            @Parameter(description = "年份") @RequestParam int year,
            @Parameter(description = "月份") @RequestParam int month) {
        return Result.ok(attendanceService.getCalendar(userId, year, month));
    }

    @Operation(summary = "个人月度汇总")
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(
            @RequestAttribute("userId") Long userId,
            @Parameter(description = "年份") @RequestParam int year,
            @Parameter(description = "月份") @RequestParam int month) {
        return Result.ok(attendanceService.getMonthlySummary(userId, year, month));
    }

    @Operation(summary = "团队今日视图（经理用）")
    @GetMapping("/team/today")
    public Result<List<Map<String, Object>>> teamToday(
            @RequestAttribute("userId") Long userId) {
        return Result.ok(attendanceService.getTeamDailyView(userId, java.time.LocalDate.now()));
    }

    @Operation(summary = "团队月度视图（经理用）")
    @GetMapping("/team/monthly")
    public Result<List<Map<String, Object>>> teamMonthly(
            @RequestAttribute("userId") Long userId,
            @Parameter(description = "年份") @RequestParam int year,
            @Parameter(description = "月份") @RequestParam int month) {
        return Result.ok(attendanceService.getTeamMonthlyView(userId, year, month));
    }

    @Operation(summary = "本周考勤摘要")
    @GetMapping("/weekly")
    public Result<Map<String, Object>> weeklySummary(@RequestAttribute("userId") Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(java.time.DayOfWeek.MONDAY);
        List<AttendanceRecord> records = attendanceService.getCalendar(userId, today.getYear(), today.getMonthValue());
        int present = 0, late = 0, early = 0;
        for (AttendanceRecord r : records) {
            LocalDate d = r.getAttendanceDate();
            if (d.isBefore(monday) || d.isAfter(today)) continue;
            switch (r.getStatus()) {
                case AttendanceRecord.STATUS_PRESENT -> present++;
                case AttendanceRecord.STATUS_LATE, AttendanceRecord.STATUS_LATE_EARLY -> { present++; late++; }
                case AttendanceRecord.STATUS_EARLY -> { present++; early++; }
            }
        }
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("weekStart", monday.toString());
        result.put("weekEnd", today.toString());
        result.put("presentDays", present);
        result.put("lateCount", late);
        result.put("earlyCount", early);
        return Result.ok(result);
    }

    @Operation(summary = "WiFi签到状态（模拟）")
    @GetMapping("/wifi-status")
    public Result<Map<String, Object>> wifiStatus() {
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("isCompanyWifi", true);
        result.put("ssid", "Attendance-Net");
        result.put("message", "已连接公司内网，可正常打卡");
        return Result.ok(result);
    }
}
