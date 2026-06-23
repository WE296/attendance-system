package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.LeaveType;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LeaveTypeMapper extends CustomBaseMapper<LeaveType> {
}
