package com.example.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ApprovalRequestDTO {
    @NotNull(message = "申请ID不能为空")
    private Long requestId;

    @NotBlank(message = "申请类型不能为空")
    private String requestType;          // leave / business_trip

    @NotBlank(message = "审批动作不能为空")
    private String action;               // approved / rejected

    @Size(max = 300, message = "审批意见不超过300字")
    private String comment;

    @Size(max = 300, message = "内部备注不超过300字")
    private String internalNote;
}
