package com.itheima.reggie.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用返回结果类，服务端响应的数据最终都会封装成此对象
 * code：1 成功，0 失败
 */
@Data
public class R<T> implements Serializable {

    private Integer code;
    private String msg;
    private T data;

    public static <T> R<T> success(T object) {
        R<T> r = new R<>();
        r.code = 1;
        r.msg = "操作成功";
        r.data = object;
        return r;
    }

    public static <T> R<T> success(String msg, T object) {
        R<T> r = new R<>();
        r.code = 1;
        r.msg = msg;
        r.data = object;
        return r;
    }

    public static <T> R<T> error(String msg) {
        R<T> r = new R<>();
        r.code = 0;
        r.msg = msg;
        return r;
    }
}
