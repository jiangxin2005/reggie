package com.itheima.reggie.common;

import java.util.regex.Pattern;

/**
 * 密码强度校验
 * 规则：长度不少于 8 位，且同时包含大写字母、小写字母、特殊字符（非字母数字）。
 * 只允许键盘上可见的 ASCII 字符，避免中文、空格混入。
 */
public class PasswordValidator {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 32;

    private static final Pattern UPPER = Pattern.compile("[A-Z]");
    private static final Pattern LOWER = Pattern.compile("[a-z]");
    private static final Pattern SPECIAL = Pattern.compile("[^A-Za-z0-9]");
    private static final Pattern VISIBLE_ASCII = Pattern.compile("[\\x21-\\x7E]+");

    /**
     * 校验密码，符合规则返回 null，不符合返回具体提示
     */
    public static String validate(String password) {
        if (password == null || password.isEmpty()) {
            return "请输入密码";
        }
        if (password.length() < MIN_LENGTH) {
            return "密码长度不能少于 8 位";
        }
        if (password.length() > MAX_LENGTH) {
            return "密码长度不能超过 32 位";
        }
        if (!VISIBLE_ASCII.matcher(password).matches()) {
            return "密码只能包含字母、数字和可见符号，不能有中文或空格";
        }
        if (!UPPER.matcher(password).find()) {
            return "密码需包含至少 1 个大写字母";
        }
        if (!LOWER.matcher(password).find()) {
            return "密码需包含至少 1 个小写字母";
        }
        if (!SPECIAL.matcher(password).find()) {
            return "密码需包含至少 1 个特殊字符（如 @ # $ ! %）";
        }
        return null;
    }
}
