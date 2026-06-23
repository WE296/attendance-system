package com.example.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

@Data
@TableName("attendance_records")
public class AttendanceRecord {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate attendanceDate;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;
    private BigDecimal workHours;
    private String status;           // pending/present/late/early/late_early/leave/business_trip/absent/holiday
    private String relatedType;      // leave_request / business_trip / null
    private Long relatedRequestId;
    private java.math.BigDecimal latitude;
    private java.math.BigDecimal longitude;
    private String locationAddress;
    private Integer isAnomaly;
    private String anomalyReason;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public static final String STATUS_PRESENT = "present";
    public static final String STATUS_LATE = "late";
    public static final String STATUS_EARLY = "early";
    public static final String STATUS_LATE_EARLY = "late_early";
    public static final String STATUS_LEAVE = "leave";
    public static final String STATUS_BUSINESS_TRIP = "business_trip";
    public static final String STATUS_ABSENT = "absent";
    public static final String STATUS_HOLIDAY = "holiday";
    public static final String STATUS_PENDING = "pending";
}
