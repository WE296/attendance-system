package com.example.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("attendance_stats")
public class AttendanceStat {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long departmentId;
    private String periodType;       // monthly / yearly
    private String periodValue;      // YYYY-MM / YYYY
    private BigDecimal shouldAttend;
    private BigDecimal actualAttend;
    private Integer lateCount;
    private Integer earlyCount;
    private Integer absentCount;
    private String leaveDetails;     // JSON
    private BigDecimal tripDays;
    private BigDecimal attendanceRate;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public static final String PERIOD_MONTHLY = "monthly";
    public static final String PERIOD_YEARLY = "yearly";
}
