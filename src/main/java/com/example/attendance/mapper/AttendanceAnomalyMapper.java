package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.AttendanceAnomaly;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AttendanceAnomalyMapper extends CustomBaseMapper<AttendanceAnomaly> {
}
