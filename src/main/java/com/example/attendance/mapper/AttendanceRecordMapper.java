package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.AttendanceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface AttendanceRecordMapper extends CustomBaseMapper<AttendanceRecord> {

    @Select("SELECT * FROM attendance_records WHERE user_id = #{userId} AND attendance_date BETWEEN #{startDate} AND #{endDate} ORDER BY attendance_date")
    List<AttendanceRecord> selectByUserDateRange(@Param("userId") Long userId,
                                                  @Param("startDate") LocalDate startDate,
                                                  @Param("endDate") LocalDate endDate);

    @Select("SELECT * FROM attendance_records WHERE attendance_date = #{date}")
    List<AttendanceRecord> selectByDate(@Param("date") LocalDate date);

    @Select("SELECT * FROM attendance_records WHERE user_id = #{userId} AND attendance_date = #{date}")
    AttendanceRecord selectByUserAndDate(@Param("userId") Long userId, @Param("date") LocalDate date);
}
