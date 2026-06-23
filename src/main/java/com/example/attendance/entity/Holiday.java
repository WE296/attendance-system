package com.example.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("holidays")
public class Holiday {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate holidayDate;
    private String holidayType;      // holiday / workday_swap
    private String description;
    private Integer year;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public static final String TYPE_HOLIDAY = "holiday";
    public static final String TYPE_WORKDAY_SWAP = "workday_swap";
}
