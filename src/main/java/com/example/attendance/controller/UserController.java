package com.example.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.Result;
import com.example.attendance.dto.UserCreateDTO;
import com.example.attendance.entity.User;
import com.example.attendance.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户管理", description = "用户增删改查（管理员专用）")
@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "用户列表（分页）")
    @GetMapping
    public Result<Page<User>> list(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "部门ID") @RequestParam(required = false) Long departmentId,
            @Parameter(description = "状态") @RequestParam(required = false) Integer status) {
        return Result.ok(userService.list(page, size, keyword, departmentId, status));
    }

    @Operation(summary = "查看用户详情")
    @GetMapping("/{id}")
    public Result<User> detail(@Parameter(description = "用户ID") @PathVariable Long id) {
        return Result.ok(userService.getById(id));
    }

    @Operation(summary = "新增用户")
    @PostMapping
    public Result<User> create(@Valid @RequestBody UserCreateDTO dto) {
        return Result.ok("创建成功", userService.create(dto));
    }

    @Operation(summary = "编辑用户")
    @PutMapping("/{id}")
    public Result<User> update(@PathVariable Long id, @Valid @RequestBody UserCreateDTO dto) {
        return Result.ok("更新成功", userService.update(id, dto));
    }

    @Operation(summary = "删除用户（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok("删除成功", null);
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<Void> updatePassword(
            @RequestAttribute("userId") Long userId,
            @Parameter(description = "旧密码") @RequestParam String oldPassword,
            @Parameter(description = "新密码") @RequestParam String newPassword) {
        userService.updatePassword(userId, oldPassword, newPassword);
        return Result.ok("密码修改成功", null);
    }
}
