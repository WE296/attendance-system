package com.example.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("attendance_anomalies")
public class AttendanceAnomaly {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String anomalyType;      // absent_consecutive/late_frequent/pending_miss/absent_suspect
    private String anomalyLevel;     // minor/normal/severe
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;
    private String description;
    private String status;           // pending/confirmed/ignored
    private Long handledBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime handledAt;
    private String handleComment;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_CONFIRMED = "confirmed";
    public static final String STATUS_IGNORED = "ignored";
}
