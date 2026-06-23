package com.example.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.Result;
import com.example.attendance.dto.BusinessTripDTO;
import com.example.attendance.entity.BusinessTrip;
import com.example.attendance.service.BusinessTripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "出差申请", description = "出差申请提交、查询、撤回")
@RestController
@RequestMapping("/trips")
@RequiredArgsConstructor
public class BusinessTripController {

    private final BusinessTripService businessTripService;

    @Operation(summary = "提交出差申请")
    @PostMapping
    public Result<BusinessTrip> submit(@Valid @RequestBody BusinessTripDTO dto,
                                        @RequestAttribute("userId") Long userId) {
        return Result.ok("申请提交成功", businessTripService.submit(dto, userId));
    }

    @Operation(summary = "查询我的出差申请列表")
    @GetMapping
    public Result<Page<BusinessTrip>> list(
            @RequestAttribute("userId") Long userId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "状态筛选") @RequestParam(required = false) String status) {
        return Result.ok(businessTripService.listByUser(userId, page, size, status));
    }

    @Operation(summary = "查看出差申请详情")
    @GetMapping("/{id}")
    public Result<BusinessTrip> detail(@PathVariable Long id) {
        return Result.ok(businessTripService.getById(id));
    }

    @Operation(summary = "撤回出差申请")
    @PutMapping("/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id,
                                  @RequestAttribute("userId") Long userId) {
        businessTripService.withdraw(id, userId);
        return Result.ok("已撤回", null);
    }

    @Operation(summary = "查询待审批列表")
    @GetMapping("/pending")
    public Result<Page<BusinessTrip>> listPending(
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size) {
        if ("admin".equals(role) || "hr".equals(role)) {
            return Result.ok(businessTripService.listAllPending(page, size));
        }
        return Result.ok(businessTripService.listPending(userId, page, size));
    }
}
