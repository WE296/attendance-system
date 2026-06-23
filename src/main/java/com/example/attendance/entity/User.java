package com.example.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("users")
public class User {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String username;
    private String passwordHash;
    private String realName;
    private String email;
    private String phone;
    private String employeeNo;
    private Long departmentId;
    private Long roleId;
    private Long managerId;
    private Integer status;          // 1=在职 0=离职 2=冻结
    private String gender;
    private LocalDate hireDate;
    private LocalDate leaveDate;
    private LocalDateTime lastLoginAt;
    private Integer loginAttempts;
    private LocalDateTime lockedUntil;
    private LocalDateTime passwordChangedAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer isDeleted;

    public static final int STATUS_ACTIVE = 1;
    public static final int STATUS_LEFT = 0;
    public static final int STATUS_FROZEN = 2;
}
