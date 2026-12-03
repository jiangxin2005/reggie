package com.itheima.reggie.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLIntegrityConstraintViolationException;

/**
 * 全局异常处理
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常 */
    @ExceptionHandler(CustomException.class)
    public R<String> exceptionHandler(CustomException ex) {
        log.error("业务异常：{}", ex.getMessage());
        return R.error(ex.getMessage());
    }

    /** 数据库唯一约束异常，例如账号、手机号重复 */
    @ExceptionHandler({SQLIntegrityConstraintViolationException.class, DuplicateKeyException.class})
    public R<String> sqlExceptionHandler(Exception ex) {
        log.error("唯一约束异常：{}", ex.getMessage());
        return R.error("账号或手机号已存在，请更换后重试");
    }

    @ExceptionHandler(Exception.class)
    public R<String> otherExceptionHandler(Exception ex) {
        log.error("系统异常", ex);
        return R.error("系统繁忙，请稍后再试");
    }
}
