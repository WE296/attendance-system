package com.example.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResultDTO {
    private String token;
    private Long userId;
    private String username;
    private String realName;
    private String role;
    private String departmentName;
}
