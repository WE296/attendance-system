package com.example.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.dto.UserCreateDTO;
import com.example.attendance.entity.User;

public interface UserService {
    User create(UserCreateDTO dto);
    User update(Long id, UserCreateDTO dto);
    void delete(Long id);
    User getById(Long id);
    Page<User> list(int page, int size, String keyword, Long departmentId, Integer status);
    void updatePassword(Long userId, String oldPassword, String newPassword);
}
