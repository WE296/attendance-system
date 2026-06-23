package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.LeaveRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface LeaveRequestMapper extends CustomBaseMapper<LeaveRequest> {

    @Select("""
        SELECT * FROM leave_requests
        WHERE user_id = #{userId}
          AND status IN ('pending', 'approved')
          AND NOT (end_date < #{startDate} OR start_date > #{endDate})
        ORDER BY created_at DESC
    """)
    List<LeaveRequest> selectConflicting(@Param("userId") Long userId,
                                          @Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate);

}
