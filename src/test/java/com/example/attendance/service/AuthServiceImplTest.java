package com.example.attendance.service;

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
import com.example.attendance.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthServiceImpl — 登录认证服务测试")
class AuthServiceImplTest {

    @Mock private UserMapper userMapper;
    @Mock private RoleMapper roleMapper;
    @Mock private DepartmentMapper departmentMapper;
    @Mock private JwtUtil jwtUtil;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthServiceImpl authService;

    private static final String USERNAME = "zhangsan";
    private static final String PASSWORD = "Pass1234";
    private static final String ENCODED = "$2a$10$encoded";

    @Nested
    @DisplayName("✅ 正常登录")
    class HappyPath {
        @Test
        @DisplayName("正确用户名密码 → 登录成功返回Token")
        void shouldLoginSuccessfully() {
            User user = buildUser();
            Role role = new Role(); role.setName("employee");

            when(userMapper.selectByUsername(USERNAME)).thenReturn(user);
            when(passwordEncoder.matches(PASSWORD, ENCODED)).thenReturn(true);
            when(roleMapper.selectById(1L)).thenReturn(role);
            when(departmentMapper.selectById(1L)).thenReturn(null);
            when(jwtUtil.generateToken(any(), any(), any())).thenReturn("jwt.token.here");

            LoginDTO dto = new LoginDTO(); dto.setUsername(USERNAME); dto.setPassword(PASSWORD);
            LoginResultDTO result = authService.login(dto);

            assertThat(result.getToken()).isEqualTo("jwt.token.here");
            assertThat(result.getUsername()).isEqualTo(USERNAME);
            assertThat(result.getRole()).isEqualTo("employee");

            verify(userMapper).updateOne(user);
            assertThat(user.getLoginAttempts()).isZero();
            assertThat(user.getLockedUntil()).isNull();
        }
    }

    @Nested
    @DisplayName("❌ 登录失败")
    class LoginFailures {
        @Test
        @DisplayName("用户不存在 → 抛 BusinessException(401)")
        void shouldFailWhenUserNotFound() {
            when(userMapper.selectByUsername("unknown")).thenReturn(null);
            LoginDTO dto = new LoginDTO(); dto.setUsername("unknown"); dto.setPassword("x");

            assertThatThrownBy(() -> authService.login(dto))
                    .isInstanceOf(BusinessException.class)
                    .extracting("code").isEqualTo(401);
        }

        @Test
        @DisplayName("密码错误 → 抛 BusinessException(401) 并增加尝试次数")
        void shouldFailAndIncrementAttempts() {
            User user = buildUser();
            user.setLoginAttempts(0);
            when(userMapper.selectByUsername(USERNAME)).thenReturn(user);
            when(passwordEncoder.matches(any(), any())).thenReturn(false);

            LoginDTO dto = new LoginDTO(); dto.setUsername(USERNAME); dto.setPassword("wrong");

            assertThatThrownBy(() -> authService.login(dto))
                    .isInstanceOf(BusinessException.class)
                    .extracting("code").isEqualTo(401);

            verify(userMapper).updateOne(user);
            assertThat(user.getLoginAttempts()).isEqualTo(1);
        }

        @Test
        @DisplayName("连续失败5次 → 锁定账号")
        void shouldLockAfterFiveFailures() {
            User user = buildUser();
            user.setLoginAttempts(4);
            when(userMapper.selectByUsername(USERNAME)).thenReturn(user);
            when(passwordEncoder.matches(any(), any())).thenReturn(false);

            LoginDTO dto = new LoginDTO(); dto.setUsername(USERNAME); dto.setPassword("wrong");

            assertThatThrownBy(() -> authService.login(dto));

            assertThat(user.getLoginAttempts()).isEqualTo(5);
            assertThat(user.getLockedUntil()).isAfter(LocalDateTime.now());
        }

        @Test
        @DisplayName("账号已冻结 → 抛 BusinessException(403)")
        void shouldRejectFrozenAccount() {
            User user = buildUser();
            user.setStatus(User.STATUS_FROZEN);
            when(userMapper.selectByUsername(USERNAME)).thenReturn(user);

            LoginDTO dto = new LoginDTO(); dto.setUsername(USERNAME); dto.setPassword(PASSWORD);
            assertThatThrownBy(() -> authService.login(dto))
                    .isInstanceOf(BusinessException.class)
                    .extracting("code").isEqualTo(403);
        }

        @Test
        @DisplayName("账号已锁定 → 抛 BusinessException(403)")
        void shouldRejectLockedAccount() {
            User user = buildUser();
            user.setLockedUntil(LocalDateTime.now().plusMinutes(10));
            when(userMapper.selectByUsername(USERNAME)).thenReturn(user);

            LoginDTO dto = new LoginDTO(); dto.setUsername(USERNAME); dto.setPassword(PASSWORD);
            assertThatThrownBy(() -> authService.login(dto))
                    .isInstanceOf(BusinessException.class)
                    .extracting("code").isEqualTo(403);
        }
    }

    private User buildUser() {
        User user = new User();
        user.setId(1001L);
        user.setUsername(USERNAME);
        user.setPasswordHash(ENCODED);
        user.setRealName("张三");
        user.setRoleId(1L);
        user.setDepartmentId(1L);
        user.setStatus(User.STATUS_ACTIVE);
        user.setLoginAttempts(0);
        return user;
    }
}
