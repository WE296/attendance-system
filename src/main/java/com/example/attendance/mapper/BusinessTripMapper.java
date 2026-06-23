package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.BusinessTrip;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface BusinessTripMapper extends CustomBaseMapper<BusinessTrip> {

    @Select("""
        SELECT * FROM business_trips
        WHERE user_id = #{userId}
          AND status IN ('pending', 'approved')
          AND NOT (end_date < #{startDate} OR start_date > #{endDate})
        ORDER BY created_at DESC
    """)
    List<BusinessTrip> selectConflicting(@Param("userId") Long userId,
                                          @Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate);
}
