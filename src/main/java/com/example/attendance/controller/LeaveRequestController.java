package com.example.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.Result;
import com.example.attendance.dto.LeaveRequestDTO;
import com.example.attendance.entity.LeaveRequest;
import com.example.attendance.service.LeaveRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "请假申请", description = "请假申请提交、查询、撤回")
@RestController
@RequestMapping("/leaves")
@RequiredArgsConstructor
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;

    @Operation(summary = "提交请假申请")
    @PostMapping
    public Result<LeaveRequest> submit(@Valid @RequestBody LeaveRequestDTO dto,
                                        @RequestAttribute("userId") Long userId) {
        return Result.ok("申请提交成功", leaveRequestService.submit(dto, userId));
    }

    @Operation(summary = "查询我的请假申请列表")
    @GetMapping
    public Result<Page<LeaveRequest>> list(
            @RequestAttribute("userId") Long userId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "状态筛选") @RequestParam(required = false) String status) {
        return Result.ok(leaveRequestService.listByUser(userId, page, size, status));
    }

    @Operation(summary = "查看请假申请详情")
    @GetMapping("/{id}")
    public Result<LeaveRequest> detail(@PathVariable Long id) {
        return Result.ok(leaveRequestService.getById(id));
    }

    @Operation(summary = "撤回请假申请")
    @PutMapping("/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id,
                                  @RequestAttribute("userId") Long userId) {
        leaveRequestService.withdraw(id, userId);
        return Result.ok("已撤回", null);
    }

    @Operation(summary = "查询待审批列表")
    @GetMapping("/pending")
    public Result<Page<LeaveRequest>> listPending(
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size) {
        if ("admin".equals(role) || "hr".equals(role)) {
            return Result.ok(leaveRequestService.listAllPending(page, size));
        }
        return Result.ok(leaveRequestService.listPending(userId, page, size));
    }

    @Operation(summary = "查询请假额度")
    @GetMapping("/balance")
    public Result<Map<String, Object>> getBalance(
            @RequestAttribute("userId") Long userId,
            @Parameter(description = "年份") @RequestParam(defaultValue = "2026") int year) {
        return Result.ok(leaveRequestService.getBalance(userId, year));
    }
}
