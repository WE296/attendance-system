package com.example.attendance.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDate;

@Data
public class LeaveRequestDTO {
    @NotNull(message = "请假类型不能为空")
    private Long leaveTypeId;

    @NotNull(message = "开始日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @NotNull(message = "结束日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private Integer startPeriod = 1;    // 1=上午 2=下午
    private Integer endPeriod = 2;

    @NotBlank(message = "事由不能为空")
    @Size(min = 1, max = 500, message = "事由长度 1～500 字")
    private String reason;

    private String attachmentUrl;
}
