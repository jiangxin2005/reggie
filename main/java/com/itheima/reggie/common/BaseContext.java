package com.itheima.reggie.common;

/**
 * 基于 ThreadLocal 保存当前登录用户 id 的工具类
 * 同一个请求的过滤器、Controller、Service 在同一个线程中执行，
 * 因此可以在过滤器中 set，在公共字段填充处 get。
 */
public class BaseContext {

    private static final ThreadLocal<Long> THREAD_LOCAL = new ThreadLocal<>();

    public static void setCurrentId(Long id) {
        THREAD_LOCAL.set(id);
    }

    public static Long getCurrentId() {
        return THREAD_LOCAL.get();
    }

    public static void removeCurrentId() {
        THREAD_LOCAL.remove();
    }
}
