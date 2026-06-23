package com.example.attendance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 企业员工考勤与请假系统 — 启动类
 *
 * ORM 说明：本系统使用 MyBatis-Plus 3.5.8
 *   - BaseMapper<T>  提供内置 CRUD（insert / deleteById / updateById / selectById / selectPage 等）
 *   - LambdaQueryWrapper<T> 类型安全的动态查询条件
 *   - 分页插件 PaginationInnerInterceptor 处理物理分页
 *   - 复杂查询可配合 mapper XML 文件手写 SQL
 *
 * 日期格式：
 *   - 前端 → 后端：使用 @JsonFormat(pattern = "yyyy-MM-dd") 接收
 *   - 后端 → 前端：application.yml 已配置全局日期格式 yyyy-MM-dd HH:mm:ss
 *   - 数据库：DATE 类型对应 LocalDate，DATETIME/TIMESTAMP 对应 LocalDateTime
 */
@SpringBootApplication
@EnableTransactionManagement
public class AttendanceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AttendanceApplication.class, args);
        System.out.println("=============================================");
        System.out.println("  企业员工考勤与请假系统 启动成功");
        System.out.println("  API 文档: http://localhost:8080/api/doc.html");
        System.out.println("=============================================");
    }
}
