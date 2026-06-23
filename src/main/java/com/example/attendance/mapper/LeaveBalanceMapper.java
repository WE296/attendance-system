package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.LeaveBalance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface LeaveBalanceMapper extends CustomBaseMapper<LeaveBalance> {

    @Select("SELECT * FROM leave_balances WHERE user_id = #{userId} AND year = #{year}")
    List<LeaveBalance> selectByUserAndYear(@Param("userId") Long userId, @Param("year") int year);

    @Select("SELECT * FROM leave_balances WHERE user_id = #{userId} AND leave_type_id = #{leaveTypeId} AND year = #{year}")
    LeaveBalance selectByUserTypeYear(@Param("userId") Long userId,
                                       @Param("leaveTypeId") Long leaveTypeId,
                                       @Param("year") int year);
}
