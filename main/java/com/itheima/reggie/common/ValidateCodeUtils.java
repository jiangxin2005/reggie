package com.itheima.reggie.common;

import java.security.SecureRandom;

/**
 * 随机验证码工具类
 * 使用 SecureRandom，每次调用都会生成全新的验证码，不可预测。
 */
public class ValidateCodeUtils {

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 随机生成指定位数的纯数字验证码
     * @param length 位数，例如 4
     */
    public static String generateCode(int length) {
        if (length <= 0) {
            throw new IllegalArgumentException("验证码位数必须大于 0");
        }
        StringBuilder code = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
    }
}
