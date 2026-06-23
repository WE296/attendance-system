package com.example.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("weekly_summary")
public class WeeklySummary {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private LocalDate weekStart;
    private LocalDate weekEnd;
    private Integer workDays;
    private Integer presentDays;
    private Integer lateCount;
    private Integer earlyCount;
    private Integer absentCount;
    private BigDecimal leaveDays;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
