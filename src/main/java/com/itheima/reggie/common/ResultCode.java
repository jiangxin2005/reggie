package com.itheima.reggie.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一响应状态码枚举
 * 200 成功；400 参数错误；4001 账号或密码错误；500 系统异常
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    PASSWORD_ERROR(4001, "账号或密码错误"),
    ACCOUNT_DISABLED(4002, "账号已被禁用"),
    ACCOUNT_LOCKED(4003, "账号已锁定"),
    SYSTEM_ERROR(500, "系统繁忙，请稍后再试");

    private final Integer code;
    private final String message;
}
