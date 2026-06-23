package com.example.attendance.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.util.List;

@Data
public class BatchApprovalDTO {
    @NotEmpty(message = "申请ID列表不能为空")
    private List<Long> requestIds;

    private String requestType = "leave";    // leave / business_trip

    @Size(max = 300, message = "审批意见不超过300字")
    private String comment;
}
