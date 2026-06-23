package com.example.attendance.service;

import com.example.attendance.dto.LoginDTO;
import com.example.attendance.dto.LoginResultDTO;

public interface AuthService {
    LoginResultDTO login(LoginDTO dto);
    void logout(Long userId);
}
