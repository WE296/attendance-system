package com.example.attendance.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.BusinessException;
import com.example.attendance.common.Result;
import com.example.attendance.entity.AttendanceRecord;
import com.example.attendance.entity.RemedyRequest;
import com.example.attendance.mapper.AttendanceRecordMapper;
import com.example.attendance.mapper.RemedyRequestMapper;
import com.example.attendance.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Tag(name = "补卡管理", description = "忘打卡补卡申请与审批")
@RestController
@RequestMapping("/remedies")
@RequiredArgsConstructor
public class RemedyController {

    private final RemedyRequestMapper remedyMapper;
    private final AttendanceRecordMapper recordMapper;
    private final UserMapper userMapper;

    @Operation(summary = "提交补卡申请")
    @PostMapping
    @Transactional
    public Result<RemedyRequest> submit(@RequestBody RemedyRequest req,
                                        @RequestAttribute("userId") Long userId) {
        req.setUserId(userId);
        req.setStatus(RemedyRequest.STATUS_PENDING);
        remedyMapper.insertOne(req);
        return Result.ok("补卡申请已提交", req);
    }

    @Operation(summary = "我的补卡记录")
    @GetMapping
    public Result<List<RemedyRequest>> myRemedies(@RequestAttribute("userId") Long userId) {
        return Result.ok(remedyMapper.selectByUser(userId));
    }

    @Operation(summary = "待审批补卡（经理/管理员）")
    @GetMapping("/pending")
    public Result<List<RemedyRequest>> listPending() {
        return Result.ok(remedyMapper.selectAllPending());
    }

    @Operation(summary = "审批补卡")
    @PutMapping("/{id}/approve")
    @Transactional
    public Result<Void> approve(@PathVariable Long id,
                                 @Parameter(description = "action: approved / rejected") @RequestParam String action,
                                 @RequestAttribute("userId") Long approverId) {
        RemedyRequest remedy = remedyMapper.selectById(id);
        if (remedy == null) throw BusinessException.notFound("补卡申请不存在");
        if (!RemedyRequest.STATUS_PENDING.equals(remedy.getStatus()))
            throw BusinessException.conflict("该申请已处理");

        remedy.setStatus(action);
        remedy.setApproverId(approverId);
        remedy.setApprovedAt(LocalDateTime.now());
        remedyMapper.updateOne(remedy);

        // 审批通过 → 修正考勤记录
        if ("approved".equals(action)) {
            AttendanceRecord record = recordMapper.selectByUserAndDate(
                    remedy.getUserId(), remedy.getAttendanceDate());
            if (record == null) {
                record = new AttendanceRecord();
                record.setUserId(remedy.getUserId());
                record.setAttendanceDate(remedy.getAttendanceDate());
                record.setStatus(AttendanceRecord.STATUS_PRESENT);
                recordMapper.insertOne(record);
            }
            if ("in".equals(remedy.getClockType())) {
                record.setCheckInTime(remedy.getActualTime());
            } else {
                record.setCheckOutTime(remedy.getActualTime());
            }
            recordMapper.updateOne(record);
        }
        return Result.ok("approved".equals(action) ? "已通过" : "已驳回", null);
    }

    @Operation(summary = "今日未打卡人员（09:30后）")
    @GetMapping("/not-clocked")
    public Result<List<Map<String, Object>>> getNotClocked() {
        // 查今天有打卡记录的userId
        List<AttendanceRecord> todayRecords = recordMapper.selectByDate(java.time.LocalDate.now());
        java.util.Set<Long> clockedIds = new java.util.HashSet<>();
        for (AttendanceRecord r : todayRecords) clockedIds.add(r.getUserId());
        // 查所有在职用户减去已打卡 = 未打卡
        List<com.example.attendance.entity.User> allActive =
                userMapper.selectList(
                        new LambdaQueryWrapper<com.example.attendance.entity.User>()
                                .eq(com.example.attendance.entity.User::getStatus, 1));
        java.util.List<Map<String, Object>> notClocked = new java.util.ArrayList<>();
        for (com.example.attendance.entity.User u : allActive) {
            if (!clockedIds.contains(u.getId())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("userId", u.getId());
                m.put("realName", u.getRealName());
                m.put("departmentId", u.getDepartmentId());
                notClocked.add(m);
            }
        }
        return Result.ok(notClocked);
    }
}
