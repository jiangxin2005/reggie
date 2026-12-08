package com.itheima.reggie.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLIntegrityConstraintViolationException;

/**
 * 全局异常处理：把异常统一封装成 Result 返回
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常 */
    @ExceptionHandler(CustomException.class)
    public Result<String> exceptionHandler(CustomException ex) {
        log.error("业务异常：{}", ex.getMessage());
        return Result.error(ResultCode.SYSTEM_ERROR, ex.getMessage());
    }

    /** 数据库唯一约束异常，例如账号、手机号重复 */
    @ExceptionHandler({SQLIntegrityConstraintViolationException.class, DuplicateKeyException.class})
    public Result<String> sqlExceptionHandler(Exception ex) {
        log.error("唯一约束异常：{}", ex.getMessage());
        return Result.error(ResultCode.PARAM_ERROR, "账号或手机号已存在，请更换后重试");
    }

    /** 兜底异常 */
    @ExceptionHandler(Exception.class)
    public Result<String> otherExceptionHandler(Exception ex) {
        log.error("系统异常", ex);
        return Result.error(ResultCode.SYSTEM_ERROR);
    }
}
