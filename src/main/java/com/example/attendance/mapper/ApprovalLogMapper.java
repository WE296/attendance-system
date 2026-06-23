package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.ApprovalLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApprovalLogMapper extends CustomBaseMapper<ApprovalLog> {

    @Select("SELECT * FROM approval_logs WHERE request_type = #{requestType} AND request_id = #{requestId} ORDER BY approval_level ASC")
    List<ApprovalLog> selectByRequest(@Param("requestType") String requestType,
                                       @Param("requestId") Long requestId);

    @Select("SELECT * FROM approval_logs WHERE approver_id = #{approverId} ORDER BY created_at DESC")
    List<ApprovalLog> selectByApprover(@Param("approverId") Long approverId);
}
