package com.example.attendance.service.impl;

import com.example.attendance.common.BusinessException;
import com.example.attendance.dto.LoginDTO;
import com.example.attendance.dto.LoginResultDTO;
import com.example.attendance.entity.Department;
import com.example.attendance.entity.Role;
import com.example.attendance.entity.User;
import com.example.attendance.mapper.DepartmentMapper;
import com.example.attendance.mapper.RoleMapper;
import com.example.attendance.mapper.UserMapper;
import com.example.attendance.security.JwtUtil;
import com.example.attendance.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final DepartmentMapper departmentMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public LoginResultDTO login(LoginDTO dto) {
        // 1. 查找用户（支持用户名或工号登录）
        User user = userMapper.selectByUsername(dto.getUsername());
        if (user == null) {
            user = userMapper.selectByEmployeeNo(dto.getUsername());
        }
        if (user == null) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        // 2. 检查账号状态
        if (user.getStatus() == User.STATUS_FROZEN) {
            throw new BusinessException(403, "账号已被冻结，请联系管理员");
        }
        if (user.getStatus() == User.STATUS_LEFT) {
            throw new BusinessException(403, "账号已离职，无法登录");
        }

        // 3. 检查是否被锁定
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new BusinessException(403, "账号已锁定，请稍后再试");
        }

        // 4. 校验密码
        if (!passwordEncoder.matches(dto.getPassword(), user.getPasswordHash())) {
            int attempts = (user.getLoginAttempts() == null ? 0 : user.getLoginAttempts()) + 1;
            user.setLoginAttempts(attempts);
            // 连续失败5次，锁定30分钟
            if (attempts >= 5) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(30));
                log.warn("用户 {} 登录失败 {} 次，已锁定", dto.getUsername(), attempts);
            }
            userMapper.updateOne(user);
            throw new BusinessException(401, "用户名或密码错误");
        }

        // 5. 登录成功，重置失败计数
        user.setLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateOne(user);

        // 6. 获取角色和部门信息
        Role role = roleMapper.selectById(user.getRoleId());
        String roleName = role != null ? role.getName() : "employee";
        String deptName = null;
        if (user.getDepartmentId() != null) {
            Department dept = departmentMapper.selectById(user.getDepartmentId());
            deptName = dept != null ? dept.getName() : null;
        }

        // 7. 生成 Token
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), roleName);

        log.info("用户 {} 登录成功", dto.getUsername());

        return LoginResultDTO.builder()
                .token(token)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .role(roleName)
                .departmentName(deptName)
                .build();
    }

    @Override
    public void logout(Long userId) {
        // JWT 无状态，客户端清除 token 即可
        log.info("用户 {} 登出", userId);
    }
}
