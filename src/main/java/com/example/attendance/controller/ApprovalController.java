package com.example.attendance.controller;

import com.example.attendance.common.Result;
import com.example.attendance.dto.ApprovalRequestDTO;
import com.example.attendance.dto.BatchApprovalDTO;
import com.example.attendance.entity.ApprovalLog;
import com.example.attendance.service.ApprovalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "审批管理", description = "审批通过/驳回、批量审批、审批记录查询")
@RestController
@RequestMapping("/approvals")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;

    @Operation(summary = "审批申请（通过/驳回）")
    @PostMapping
    public Result<ApprovalLog> approve(@Valid @RequestBody ApprovalRequestDTO dto,
                                        @RequestAttribute("userId") Long approverId) {
        ApprovalLog log = approvalService.approve(dto, approverId);
        String msg = "approved".equals(dto.getAction()) ? "审批通过" : "已驳回";
        return Result.ok(msg, log);
    }

    @Operation(summary = "批量审批")
    @PostMapping("/batch")
    public Result<Map<String, Object>> batchApprove(@Valid @RequestBody BatchApprovalDTO dto,
                                                     @RequestAttribute("userId") Long approverId) {
        Map<String, Object> result = approvalService.batchApprove(dto, approverId);
        return Result.ok("批量审批完成", result);
    }

    @Operation(summary = "查看审批记录")
    @GetMapping("/logs")
    public Result<List<ApprovalLog>> getLogs(
            @Parameter(description = "申请类型") @RequestParam String requestType,
            @Parameter(description = "申请ID") @RequestParam Long requestId) {
        return Result.ok(approvalService.getApprovalLogs(requestType, requestId));
    }

    @Operation(summary = "我的审批历史")
    @GetMapping("/history")
    public Result<List<ApprovalLog>> getMyHistory(@RequestAttribute("userId") Long userId) {
        return Result.ok(approvalService.getMyApprovalHistory(userId));
    }
}
