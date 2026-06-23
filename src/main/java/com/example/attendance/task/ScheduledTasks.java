package com.example.attendance.task;

import com.example.attendance.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 系统定时任务调度
 *  — 日考勤生成
 *  — 月报/年报生成
 *  — 异常检测
 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class ScheduledTasks {

    private final AttendanceService attendanceService;

    /** 每日 00:05 — 生成当日考勤记录 */
    @Scheduled(cron = "${attendance.cron.daily-attendance}")
    public void generateDailyAttendance() {
        log.info("===== 定时任务：生成每日考勤 =====");
        try {
            LocalDate today = LocalDate.now();
            int count = attendanceService.generateDailyAttendance(today);
            log.info("每日考勤生成完成: {} 条记录", count);
        } catch (Exception e) {
            log.error("每日考勤生成失败", e);
        }
    }

    /** 每月 1 日 01:00 — 生成上月月报 */
    @Scheduled(cron = "${attendance.cron.monthly-report}")
    public void generateMonthlyReport() {
        log.info("===== 定时任务：生成月报 =====");
        try {
            LocalDate lastMonth = LocalDate.now().minusMonths(1);
            int count = attendanceService.generateMonthlyReport(
                    lastMonth.getYear(), lastMonth.getMonthValue());
            log.info("月报生成完成: {} 人", count);
        } catch (Exception e) {
            log.error("月报生成失败", e);
        }
    }

    /** 每年 1 月 1 日 02:00 — 生成上年年报 */
    @Scheduled(cron = "${attendance.cron.yearly-report}")
    public void generateYearlyReport() {
        log.info("===== 定时任务：生成年报 =====");
        try {
            int lastYear = LocalDate.now().getYear() - 1;
            int count = attendanceService.generateYearlyReport(lastYear);
            log.info("年报生成完成: {} 人", count);
        } catch (Exception e) {
            log.error("年报生成失败", e);
        }
    }

    /** 每日 19:00 — 检测考勤异常 */
    @Scheduled(cron = "${attendance.cron.anomaly-detection}")
    public void detectAnomalies() {
        log.info("===== 定时任务：检测考勤异常 =====");
        try {
            LocalDate today = LocalDate.now();
            int count = attendanceService.detectAnomalies(today);
            log.info("异常检测完成");
        } catch (Exception e) {
            log.error("异常检测失败", e);
        }
    }
}
