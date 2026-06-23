package com.example.attendance.aspect;

import com.example.attendance.entity.AuditLog;
import com.example.attendance.mapper.AuditLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 审计日志 AOP 切面
 * 自动记录关键操作的审计信息
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditLogMapper auditLogMapper;

    @Pointcut("execution(* com.example.attendance.controller.ApprovalController.*(..)) || " +
              "execution(* com.example.attendance.controller.AdminController.create*(..)) || " +
              "execution(* com.example.attendance.controller.AdminController.update*(..)) || " +
              "execution(* com.example.attendance.controller.AdminController.delete*(..)) || " +
              "execution(* com.example.attendance.controller.UserController.create(..)) || " +
              "execution(* com.example.attendance.controller.UserController.update(..)) || " +
              "execution(* com.example.attendance.controller.UserController.delete(..))")
    public void auditPointcut() {}

    @Around("auditPointcut()")
    public Object audit(ProceedingJoinPoint joinPoint) throws Throwable {
        Object result;
        String action = joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "." + joinPoint.getSignature().getName();
        Long targetId = null;

        // 提取第一个参数中的 ID
        Object[] args = joinPoint.getArgs();
        if (args.length > 0 && args[0] instanceof Long) {
            targetId = (Long) args[0];
        }

        try {
            result = joinPoint.proceed();

            // 记录成功操作
            saveAuditLog(action, targetId, true);
        } catch (Exception e) {
            saveAuditLog(action, targetId, false);
            throw e;
        }

        return result;
    }

    private void saveAuditLog(String action, Long targetId, boolean success) {
        try {
            // 从请求上下文获取 request attribute
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return;

            HttpServletRequest request = attrs.getRequest();
            Long userId = (Long) request.getAttribute("userId");
            String username = (String) request.getAttribute("username");

            AuditLog log = new AuditLog();
            log.setUserId(userId);
            log.setUsername(username);
            log.setAction(success ? action : action + ".failed");
            log.setTargetId(targetId);
            log.setIpAddress(request.getRemoteAddr());
            log.setUserAgent(request.getHeader("User-Agent"));
            auditLogMapper.insertOne(log);
        } catch (Exception e) {
            // 审计失败不影响业务
            log.warn("审计日志记录失败: {}", e.getMessage());
        }
    }
}
