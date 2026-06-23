package com.example.attendance.common;

import lombok.Getter;

/**
 * 业务异常（在 Service 层抛出，由全局异常处理器统一拦截）
 */
@Getter
public class BusinessException extends RuntimeException {

    /** 业务错误码 */
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String message) {
        super(message);
        this.code = 400;
    }

    /** 资源不存在 */
    public static BusinessException notFound(String message) {
        return new BusinessException(404, message);
    }

    /** 请求参数无效 */
    public static BusinessException badRequest(String message) {
        return new BusinessException(400, message);
    }

    /** 状态冲突（如重复审批） */
    public static BusinessException conflict(String message) {
        return new BusinessException(409, message);
    }
}
