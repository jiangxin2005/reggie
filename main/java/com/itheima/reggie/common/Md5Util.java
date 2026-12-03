package com.itheima.reggie.common;

import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

/**
 * 密码加密工具类（MD5）
 */
public class Md5Util {

    public static String encrypt(String raw) {
        if (raw == null) {
            return null;
        }
        return DigestUtils.md5DigestAsHex(raw.getBytes(StandardCharsets.UTF_8));
    }
}
