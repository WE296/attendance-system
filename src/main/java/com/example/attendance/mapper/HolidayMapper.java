package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.Holiday;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;

@Mapper
public interface HolidayMapper extends CustomBaseMapper<Holiday> {

    @Select("SELECT * FROM holidays WHERE holiday_date = #{date}")
    Holiday selectByDate(@Param("date") LocalDate date);
}
