package com.example.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("leave_balances")
public class LeaveBalance {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long leaveTypeId;
    private Integer year;
    private BigDecimal totalDays;
    private BigDecimal usedDays;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
