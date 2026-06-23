package com.example.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.common.BusinessException;
import com.example.attendance.dto.UserCreateDTO;
import com.example.attendance.entity.User;
import com.example.attendance.mapper.UserMapper;
import com.example.attendance.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public User create(UserCreateDTO dto) {
        // 检查用户名唯一性
        User existing = userMapper.selectByUsername(dto.getUsername());
        if (existing != null) {
            throw BusinessException.conflict("用户名已存在: " + dto.getUsername());
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setEmployeeNo(dto.getEmployeeNo());
        user.setRoleId(dto.getRoleId());
        user.setDepartmentId(dto.getDepartmentId());
        user.setManagerId(dto.getManagerId());
        user.setGender(dto.getGender());
        user.setHireDate(java.time.LocalDate.now());
        user.setStatus(User.STATUS_ACTIVE);

        userMapper.insertOne(user);
        log.info("创建用户成功: username={}, id={}", dto.getUsername(), user.getId());
        return user;
    }

    @Override
    @Transactional
    public User update(Long id, UserCreateDTO dto) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在: id=" + id);
        }

        // 用户名变更时检查唯一性
        if (!user.getUsername().equals(dto.getUsername())) {
            User existing = userMapper.selectByUsername(dto.getUsername());
            if (existing != null && !existing.getId().equals(id)) {
                throw BusinessException.conflict("用户名已存在: " + dto.getUsername());
            }
        }

        user.setUsername(dto.getUsername());
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        }
        user.setRealName(dto.getRealName());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setEmployeeNo(dto.getEmployeeNo());
        user.setRoleId(dto.getRoleId());
        user.setDepartmentId(dto.getDepartmentId());
        user.setManagerId(dto.getManagerId());
        user.setGender(dto.getGender());

        userMapper.updateOne(user);
        log.info("更新用户成功: id={}", id);
        return user;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在: id=" + id);
        }
        userMapper.deleteById(id);  // 软删除（is_deleted=1）
        log.info("删除用户成功: id={}", id);
    }

    @Override
    public User getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在: id=" + id);
        }
        return user;
    }

    @Override
    public Page<User> list(int pageNum, int pageSize, String keyword, Long departmentId, Integer status) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w
                    .like(User::getUsername, keyword)
                    .or()
                    .like(User::getRealName, keyword)
                    .or()
                    .like(User::getEmployeeNo, keyword));
        }
        if (departmentId != null) {
            wrapper.eq(User::getDepartmentId, departmentId);
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        wrapper.orderByDesc(User::getCreatedAt);

        Page<User> page = new Page<>(pageNum, pageSize);
        return userMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional
    public void updatePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw BusinessException.badRequest("原密码错误");
        }
        if (newPassword.length() < 8) {
            throw BusinessException.badRequest("新密码长度不能少于8位");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userMapper.updateOne(user);
        log.info("用户 {} 修改密码成功", userId);
    }
}
