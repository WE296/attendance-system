package com.example.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("notifications")
public class Notification {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String type;             // approval_request/approval_result/anomaly_alert/system_notice
    private String title;
    private String content;
    private String relatedType;
    private Long relatedId;
    private Integer isRead;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime readAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    public static final String TYPE_APPROVAL_REQUEST = "approval_request";
    public static final String TYPE_APPROVAL_RESULT = "approval_result";
    public static final String TYPE_ANOMALY_ALERT = "anomaly_alert";
    public static final String TYPE_SYSTEM_NOTICE = "system_notice";
}
