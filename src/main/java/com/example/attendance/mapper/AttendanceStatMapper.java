package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.AttendanceStat;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AttendanceStatMapper extends CustomBaseMapper<AttendanceStat> {
}
