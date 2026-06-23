package com.example.attendance.mapper;

import com.example.attendance.entity.WeeklySummary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDate;

@Mapper
public interface WeeklySummaryMapper extends CustomBaseMapper<WeeklySummary> {

    @Select("SELECT * FROM weekly_summary WHERE user_id = #{userId} AND week_start = #{weekStart}")
    WeeklySummary selectByUserWeek(@Param("userId") Long userId, @Param("weekStart") LocalDate weekStart);
}
