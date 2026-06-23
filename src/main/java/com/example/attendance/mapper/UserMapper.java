package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.attendance.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper extends CustomBaseMapper<User> {

    @Select("SELECT * FROM users WHERE username = #{username} AND is_deleted = 0")
    User selectByUsername(@Param("username") String username);

    @Select("SELECT * FROM users WHERE employee_no = #{employeeNo} AND is_deleted = 0")
    User selectByEmployeeNo(@Param("employeeNo") String employeeNo);

    @Select("SELECT * FROM users WHERE manager_id = #{managerId} AND is_deleted = 0 AND status = 1")
    java.util.List<User> selectByManagerId(@Param("managerId") Long managerId);

    @Select("SELECT * FROM users WHERE department_id = #{departmentId} AND is_deleted = 0")
    java.util.List<User> selectByDepartmentId(@Param("departmentId") Long departmentId);
}
