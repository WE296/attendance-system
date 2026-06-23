package com.example.attendance.controller;

import com.example.attendance.common.Result;
import com.example.attendance.dto.LoginDTO;
import com.example.attendance.dto.LoginResultDTO;
import com.example.attendance.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "认证管理", description = "用户登录、登出")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<LoginResultDTO> login(@Valid @RequestBody LoginDTO dto) {
        LoginResultDTO result = authService.login(dto);
        return Result.ok("登录成功", result);
    }

    @Operation(summary = "用户登出")
    @PostMapping("/logout")
    public Result<Void> logout(@RequestAttribute("userId") Long userId) {
        authService.logout(userId);
        return Result.ok("已登出", null);
    }

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/me")
    public Result<LoginResultDTO> me(@RequestAttribute("userId") Long userId,
                                      @RequestAttribute("username") String username,
                                      @RequestAttribute("role") String role) {
        return Result.ok(LoginResultDTO.builder()
                .userId(userId)
                .username(username)
                .role(role)
                .build());
    }
}
