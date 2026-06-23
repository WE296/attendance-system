package com.example.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.attendance.entity.*;
import com.example.attendance.mapper.*;
import com.example.attendance.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRecordMapper recordMapper;
    private final AttendanceStatMapper statMapper;
    private final AttendanceAnomalyMapper anomalyMapper;
    private final UserMapper userMapper;
    private final HolidayMapper holidayMapper;
    private final LeaveRequestMapper leaveRequestMapper;
    private final BusinessTripMapper businessTripMapper;
    private final NotificationMapper notificationMapper;
    private final SystemConfigMapper systemConfigMapper;

    // 默认工作时间
    private static final LocalTime DEFAULT_WORK_START = LocalTime.of(9, 0);
    private static final LocalTime DEFAULT_WORK_END = LocalTime.of(18, 0);

    @Override
    @Transactional
    public Map<String, Object> clock(Long userId, java.math.BigDecimal lat,
                                      java.math.BigDecimal lng, String address) {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();

        AttendanceRecord record = recordMapper.selectByUserAndDate(userId, today);
        boolean isCheckIn = (record == null);

        if (record == null) {
            // 上班打卡
            record = new AttendanceRecord();
            record.setUserId(userId);
            record.setAttendanceDate(today);
            record.setCheckInTime(now);
            record.setLatitude(lat);
            record.setLongitude(lng);
            record.setLocationAddress(address);
            record.setStatus(AttendanceRecord.STATUS_PRESENT);
            recordMapper.insertOne(record);
        } else if (record.getCheckOutTime() == null) {
            // 下班打卡
            record.setCheckOutTime(now);
            long minutes = java.time.temporal.ChronoUnit.MINUTES.between(
                    record.getCheckInTime(), now);
            record.setWorkHours(new java.math.BigDecimal(minutes)
                    .divide(new java.math.BigDecimal("60"), 2, java.math.RoundingMode.HALF_UP));

            // 判断迟到/早退
            boolean late = record.getCheckInTime().isAfter(DEFAULT_WORK_START);
            boolean early = now.isBefore(DEFAULT_WORK_END);
            if (late && early) record.setStatus(AttendanceRecord.STATUS_LATE_EARLY);
            else if (late) record.setStatus(AttendanceRecord.STATUS_LATE);
            else if (early) record.setStatus(AttendanceRecord.STATUS_EARLY);
            else record.setStatus(AttendanceRecord.STATUS_PRESENT);

            recordMapper.updateOne(record);
        } else {
            throw new com.example.attendance.common.BusinessException(
                    409, "今日已完成打卡，请勿重复操作");
        }

        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("type", isCheckIn ? "上班打卡" : "下班打卡");
        result.put("time", now.toString());
        result.put("status", record.getStatus());
        return result;
    }

    @Override
    public Map<String, Object> getTodayStatus(Long userId) {
        AttendanceRecord record = recordMapper.selectByUserAndDate(userId, LocalDate.now());
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("clockedIn", record != null);
        result.put("clockedOut", record != null && record.getCheckOutTime() != null);
        result.put("checkInTime", record != null ? record.getCheckInTime() : null);
        result.put("checkOutTime", record != null ? record.getCheckOutTime() : null);
        result.put("status", record != null ? record.getStatus() : "not_clocked");
        result.put("latitude", record != null ? record.getLatitude() : null);
        result.put("longitude", record != null ? record.getLongitude() : null);
        result.put("locationAddress", record != null ? record.getLocationAddress() : null);
        return result;
    }

    @Override
    @Transactional
    public int generateDailyAttendance(LocalDate date) {
        // 检查是否为节假日
        Holiday holiday = holidayMapper.selectByDate(date);
        if (holiday != null && Holiday.TYPE_HOLIDAY.equals(holiday.getHolidayType())) {
            log.info("{} 是节假日，跳过考勤生成", date);
            return 0;
        }

        // 周末跳过
        DayOfWeek dow = date.getDayOfWeek();
        boolean isWorkdaySwap = holiday != null && Holiday.TYPE_WORKDAY_SWAP.equals(holiday.getHolidayType());
        if ((dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) && !isWorkdaySwap) {
            log.info("{} 是周末，跳过考勤生成", date);
            return 0;
        }

        // 获取所有在职用户
        LambdaQueryWrapper<User> userWrapper = new LambdaQueryWrapper<>();
        userWrapper.eq(User::getStatus, User.STATUS_ACTIVE);
        List<User> activeUsers = userMapper.selectList(userWrapper);

        int count = 0;
        LocalTime workStart = getWorkStartTime();
        LocalTime workEnd = getWorkEndTime();

        for (User user : activeUsers) {
            // 检查是否已存在记录
            AttendanceRecord existing = recordMapper.selectByUserAndDate(user.getId(), date);
            if (existing != null) continue;

            AttendanceRecord record = new AttendanceRecord();
            record.setUserId(user.getId());
            record.setAttendanceDate(date);

            // 模拟打卡时间（09:05 签到，18:05 签退）
            record.setCheckInTime(workStart.plusMinutes(5));
            record.setCheckOutTime(workEnd.plusMinutes(5));

            // 检查迟到/早退
            boolean late = record.getCheckInTime().isAfter(workStart);
            boolean early = record.getCheckOutTime().isBefore(workEnd);

            // 检查请假/出差关联
            LeaveRequest leaveReq = findApprovedLeave(user.getId(), date);
            BusinessTrip tripReq = findApprovedTrip(user.getId(), date);

            if (leaveReq != null) {
                record.setStatus(AttendanceRecord.STATUS_LEAVE);
                record.setRelatedType("leave_request");
                record.setRelatedRequestId(leaveReq.getId());
            } else if (tripReq != null) {
                record.setStatus(AttendanceRecord.STATUS_BUSINESS_TRIP);
                record.setRelatedType("business_trip");
                record.setRelatedRequestId(tripReq.getId());
            } else if (late && early) {
                record.setStatus(AttendanceRecord.STATUS_LATE_EARLY);
            } else if (late) {
                record.setStatus(AttendanceRecord.STATUS_LATE);
            } else if (early) {
                record.setStatus(AttendanceRecord.STATUS_EARLY);
            } else {
                record.setStatus(AttendanceRecord.STATUS_PRESENT);
            }

            // 计算工时
            long workMinutes = ChronoUnit.MINUTES.between(record.getCheckInTime(), record.getCheckOutTime());
            record.setWorkHours(new BigDecimal(workMinutes).divide(new BigDecimal("60"), 2, RoundingMode.HALF_UP));

            recordMapper.insertOne(record);
            count++;
        }

        log.info("生成考勤完成: date={}, count={}", date, count);
        return count;
    }

    @Override
    public List<AttendanceRecord> getCalendar(Long userId, int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        return recordMapper.selectByUserDateRange(userId, start, end);
    }

    @Override
    public Map<String, Object> getMonthlySummary(Long userId, int year, int month) {
        List<AttendanceRecord> records = getCalendar(userId, year, month);
        int present = 0, late = 0, early = 0, leaveCount = 0, trip = 0, absent = 0;
        for (AttendanceRecord r : records) {
            switch (r.getStatus()) {
                case AttendanceRecord.STATUS_PRESENT -> present++;
                case AttendanceRecord.STATUS_LATE, AttendanceRecord.STATUS_LATE_EARLY -> late++;
                case AttendanceRecord.STATUS_EARLY -> early++;
                case AttendanceRecord.STATUS_LEAVE -> leaveCount++;
                case AttendanceRecord.STATUS_BUSINESS_TRIP -> trip++;
                case AttendanceRecord.STATUS_ABSENT -> absent++;
            }
        }
        // 计算出勤率：实际出勤天数(含迟到早退) / (总天数 - 请假 - 出差)
        int actualWork = present + late + early;
        int workDays = records.size() - leaveCount - trip;
        String rate = workDays > 0
                ? new BigDecimal(actualWork).multiply(new BigDecimal("100"))
                    .divide(new BigDecimal(workDays), 1, RoundingMode.HALF_UP) + "%"
                : "—";

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("year", year);
        result.put("month", month);
        result.put("totalDays", records.size());
        result.put("presentDays", actualWork);
        result.put("lateCount", late);
        result.put("earlyCount", early);
        result.put("leaveDays", leaveCount);
        result.put("tripDays", trip);
        result.put("absentDays", absent);
        result.put("rate", rate);
        return result;
    }

    @Override
    public List<Map<String, Object>> getTeamDailyView(Long managerId, LocalDate date) {
        List<User> subordinates = userMapper.selectByManagerId(managerId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (User sub : subordinates) {
            AttendanceRecord record = recordMapper.selectByUserAndDate(sub.getId(), date);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("userId", sub.getId());
            item.put("realName", sub.getRealName());
            item.put("status", record != null ? record.getStatus() : "no_record");
            item.put("checkInTime", record != null ? record.getCheckInTime() : null);
            item.put("checkOutTime", record != null ? record.getCheckOutTime() : null);
            result.add(item);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getTeamMonthlyView(Long managerId, int year, int month) {
        List<User> subordinates = userMapper.selectByManagerId(managerId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (User sub : subordinates) {
            Map<String, Object> summary = getMonthlySummary(sub.getId(), year, month);
            summary.put("userId", sub.getId());
            summary.put("realName", sub.getRealName());
            result.add(summary);
        }
        return result;
    }

    @Override
    @Transactional
    public int generateMonthlyReport(int year, int month) {
        List<User> activeUsers = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getStatus, User.STATUS_ACTIVE));
        int count = 0;
        String periodValue = String.format("%d-%02d", year, month);

        for (User user : activeUsers) {
            Map<String, Object> summary = getMonthlySummary(user.getId(), year, month);
            AttendanceStat stat = new AttendanceStat();
            stat.setUserId(user.getId());
            stat.setDepartmentId(user.getDepartmentId());
            stat.setPeriodType(AttendanceStat.PERIOD_MONTHLY);
            stat.setPeriodValue(periodValue);
            stat.setShouldAttend(new BigDecimal(String.valueOf(summary.get("totalDays"))));
            stat.setActualAttend(new BigDecimal(String.valueOf(summary.get("presentDays"))));
            stat.setLateCount((Integer) summary.get("lateCount"));
            stat.setEarlyCount((Integer) summary.get("earlyCount"));
            stat.setAbsentCount((Integer) summary.get("absentDays"));
            stat.setTripDays(new BigDecimal(String.valueOf(summary.get("tripDays"))));
            stat.setAttendanceRate(calcRate(summary));
            statMapper.insertOne(stat);
            count++;
        }
        log.info("月报生成完成: {}年{}月, {}人", year, month, count);
        return count;
    }

    @Override
    @Transactional
    public int generateYearlyReport(int year) {
        List<User> activeUsers = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getStatus, User.STATUS_ACTIVE));
        int count = 0;
        String periodValue = String.valueOf(year);

        for (User user : activeUsers) {
            // 聚合12个月报
            LambdaQueryWrapper<AttendanceStat> statWrapper = new LambdaQueryWrapper<>();
            statWrapper.eq(AttendanceStat::getUserId, user.getId())
                       .eq(AttendanceStat::getPeriodType, AttendanceStat.PERIOD_MONTHLY)
                       .likeRight(AttendanceStat::getPeriodValue, String.valueOf(year));
            List<AttendanceStat> monthlyStats = statMapper.selectList(statWrapper);

            BigDecimal shouldAttend = BigDecimal.ZERO;
            BigDecimal actualAttend = BigDecimal.ZERO;
            int lateCount = 0, earlyCount = 0, absentCount = 0;
            BigDecimal tripDays = BigDecimal.ZERO;

            for (AttendanceStat ms : monthlyStats) {
                shouldAttend = shouldAttend.add(ms.getShouldAttend());
                actualAttend = actualAttend.add(ms.getActualAttend());
                lateCount += ms.getLateCount();
                earlyCount += ms.getEarlyCount();
                absentCount += ms.getAbsentCount();
                tripDays = tripDays.add(ms.getTripDays());
            }

            AttendanceStat yearStat = new AttendanceStat();
            yearStat.setUserId(user.getId());
            yearStat.setDepartmentId(user.getDepartmentId());
            yearStat.setPeriodType(AttendanceStat.PERIOD_YEARLY);
            yearStat.setPeriodValue(periodValue);
            yearStat.setShouldAttend(shouldAttend);
            yearStat.setActualAttend(actualAttend);
            yearStat.setLateCount(lateCount);
            yearStat.setEarlyCount(earlyCount);
            yearStat.setAbsentCount(absentCount);
            yearStat.setTripDays(tripDays);
            if (shouldAttend.compareTo(BigDecimal.ZERO) > 0) {
                yearStat.setAttendanceRate(
                        actualAttend.divide(shouldAttend, 4, RoundingMode.HALF_UP)
                                .multiply(new BigDecimal("100")));
            }
            statMapper.insertOne(yearStat);
            count++;
        }
        log.info("年报生成完成: {}年, {}人", year, count);
        return count;
    }

    @Override
    @Transactional
    public int detectAnomalies(LocalDate date) {
        int count = 0;
        List<User> activeUsers = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getStatus, User.STATUS_ACTIVE));

        for (User user : activeUsers) {
            // 1. 连续缺勤检测（最近3天）
            checkConsecutiveAbsent(user, date);

            // 2. 月迟到频繁检测
            checkFrequentLate(user, date);
        }

        log.info("异常检测完成: date={}", date);
        return count;
    }

    // ==================== 私有辅助方法 ====================

    private LeaveRequest findApprovedLeave(Long userId, LocalDate date) {
        LambdaQueryWrapper<LeaveRequest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LeaveRequest::getUserId, userId)
               .eq(LeaveRequest::getStatus, LeaveRequest.STATUS_APPROVED)
               .le(LeaveRequest::getStartDate, date)
               .ge(LeaveRequest::getEndDate, date);
        List<LeaveRequest> list = leaveRequestMapper.selectList(wrapper);
        return list.isEmpty() ? null : list.get(0);
    }

    private BusinessTrip findApprovedTrip(Long userId, LocalDate date) {
        LambdaQueryWrapper<BusinessTrip> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BusinessTrip::getUserId, userId)
               .eq(BusinessTrip::getStatus, BusinessTrip.STATUS_APPROVED)
               .le(BusinessTrip::getStartDate, date)
               .ge(BusinessTrip::getEndDate, date);
        List<BusinessTrip> list = businessTripMapper.selectList(wrapper);
        return list.isEmpty() ? null : list.get(0);
    }

    private void checkConsecutiveAbsent(User user, LocalDate date) {
        // 检查最近3天是否连续缺勤
        int consecutiveAbsent = 0;
        for (int i = 0; i < 3; i++) {
            LocalDate checkDate = date.minusDays(i);
            AttendanceRecord record = recordMapper.selectByUserAndDate(user.getId(), checkDate);
            if (record == null || AttendanceRecord.STATUS_ABSENT.equals(record.getStatus())
                    || AttendanceRecord.STATUS_PENDING.equals(record.getStatus())) {
                consecutiveAbsent++;
            } else {
                break;
            }
        }
        if (consecutiveAbsent >= 3) {
            createAnomaly(user.getId(), "absent_consecutive", "severe",
                    date.minusDays(2), date,
                    String.format("连续 %d 天缺勤", consecutiveAbsent));
        }
    }

    private void checkFrequentLate(User user, LocalDate date) {
        LocalDate monthStart = date.withDayOfMonth(1);
        LambdaQueryWrapper<AttendanceRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AttendanceRecord::getUserId, user.getId())
               .between(AttendanceRecord::getAttendanceDate, monthStart, date)
               .in(AttendanceRecord::getStatus,
                       AttendanceRecord.STATUS_LATE, AttendanceRecord.STATUS_LATE_EARLY);
        long lateCount = recordMapper.selectCount(wrapper);
        if (lateCount >= 5) {
            createAnomaly(user.getId(), "late_frequent", "normal",
                    monthStart, date,
                    String.format("本月已迟到 %d 次", lateCount));
        }
    }

    private void createAnomaly(Long userId, String type, String level,
                                LocalDate start, LocalDate end, String description) {
        // 检查是否已存在相同异常
        LambdaQueryWrapper<AttendanceAnomaly> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AttendanceAnomaly::getUserId, userId)
               .eq(AttendanceAnomaly::getAnomalyType, type)
               .eq(AttendanceAnomaly::getStatus, AttendanceAnomaly.STATUS_PENDING)
               .eq(AttendanceAnomaly::getStartDate, start);
        if (anomalyMapper.selectCount(wrapper) > 0) return;

        AttendanceAnomaly anomaly = new AttendanceAnomaly();
        anomaly.setUserId(userId);
        anomaly.setAnomalyType(type);
        anomaly.setAnomalyLevel(level);
        anomaly.setStartDate(start);
        anomaly.setEndDate(end);
        anomaly.setDescription(description);
        anomaly.setStatus(AttendanceAnomaly.STATUS_PENDING);
        anomalyMapper.insertOne(anomaly);

        // 通知用户和经理
        User user = userMapper.selectById(userId);
        String title = "考勤异常提醒";
        String content = description + "，请关注";
        sendNotification(userId, title, content);
        if (user != null && user.getManagerId() != null) {
            sendNotification(user.getManagerId(),
                    "下属考勤异常提醒",
                    String.format("%s: %s", user.getRealName(), description));
        }
    }

    private void sendNotification(Long userId, String title, String content) {
        Notification notif = new Notification();
        notif.setUserId(userId);
        notif.setType(Notification.TYPE_ANOMALY_ALERT);
        notif.setTitle(title);
        notif.setContent(content);
        notificationMapper.insertOne(notif);
    }

    private BigDecimal calcRate(Map<String, Object> summary) {
        int total = ((Number) summary.get("totalDays")).intValue();
        int present = ((Number) summary.get("presentDays")).intValue();
        if (total == 0) return BigDecimal.ZERO;
        return new BigDecimal(present)
                .divide(new BigDecimal(total), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));
    }

    private LocalTime getWorkStartTime() {
        try {
            String val = systemConfigMapper.selectValueByKey("work_start_time");
            return val != null ? LocalTime.parse(val) : DEFAULT_WORK_START;
        } catch (Exception e) {
            return DEFAULT_WORK_START;
        }
    }

    private LocalTime getWorkEndTime() {
        try {
            String val = systemConfigMapper.selectValueByKey("work_end_time");
            return val != null ? LocalTime.parse(val) : DEFAULT_WORK_END;
        } catch (Exception e) {
            return DEFAULT_WORK_END;
        }
    }
}
