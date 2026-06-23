package com.example.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("approval_logs")
public class ApprovalLog {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String requestType;      // leave / business_trip
    private Long requestId;
    private Long approverId;
    private Integer approvalLevel;
    private String action;           // approved / rejected
    private String comment;
    private String internalNote;
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    public static final String REQUEST_TYPE_LEAVE = "leave";
    public static final String REQUEST_TYPE_BUSINESS_TRIP = "business_trip";
    public static final String ACTION_APPROVED = "approved";
    public static final String ACTION_REJECTED = "rejected";
}
