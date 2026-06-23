package com.example.attendance.mapper;

import com.example.attendance.entity.RemedyRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface RemedyRequestMapper extends CustomBaseMapper<RemedyRequest> {

    @Select("SELECT * FROM remedy_requests WHERE user_id = #{userId} ORDER BY created_at DESC")
    List<RemedyRequest> selectByUser(@Param("userId") Long userId);

    @Select("SELECT * FROM remedy_requests WHERE status = 'pending' ORDER BY created_at ASC")
    List<RemedyRequest> selectAllPending();
}
