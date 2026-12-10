package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.reggie.common.Md5Util;
import com.itheima.reggie.common.PasswordValidator;
import com.itheima.reggie.common.R;
import com.itheima.reggie.common.Result;
import com.itheima.reggie.common.ResultCode;
import com.itheima.reggie.common.ValidateCodeUtils;
import com.itheima.reggie.entity.User;
import com.itheima.reggie.service.LoginAttemptService;
import com.itheima.reggie.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * 用户端顾客注册、登录、退出
 * 支持两种登录方式：手机号 + 密码、手机号 + 验证码
 */
@Slf4j
@RestController
@RequestMapping("/user")
public class UserController {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    /** 验证码有效期：5 分钟 */
    private static final long CODE_EXPIRE_MILLIS = 5 * 60 * 1000L;

    /** Session 中保存验证码生成时间的 key 后缀 */
    private static final String CODE_TIME_SUFFIX = ":sendTime";

    @Autowired
    private UserService userService;

    @Autowired
    private LoginAttemptService loginAttemptService;

    /**
     * 发送验证码
     * 每次调用都会用 SecureRandom 重新生成，旧验证码立即失效，5 分钟内有效。
     * 演示环境把验证码直接返回给页面，真实项目应改成调用短信平台，不在响应里返回。
     */
    @PostMapping("/sendMsg")
    public R<String> sendMsg(@RequestBody User user, HttpSession session) {
        String phone = user.getPhone();
        if (!StringUtils.hasText(phone) || !PHONE_PATTERN.matcher(phone).matches()) {
            return R.error("请输入正确的手机号");
        }

        String code = ValidateCodeUtils.generateCode(6);
        // 以手机号为 key 存入 Session，同时记录生成时间用于判断是否过期
        session.setAttribute(phone, code);
        session.setAttribute(phone + CODE_TIME_SUFFIX, System.currentTimeMillis());
        log.info("为手机号 {} 生成随机验证码：{}，有效期 5 分钟", phone, code);

        return R.success("验证码已发送，演示环境验证码：" + code + "（5 分钟内有效）");
    }

    /**
     * 用户登录：手机号 + 验证码，或 手机号 + 密码
     */
    @PostMapping("/login")
    public Result<User> login(@RequestBody Map<String, String> params, HttpSession session) {
        String phone = params.get("phone");
        String code = params.get("code");
        String password = params.get("password");

        if (!StringUtils.hasText(phone) || !PHONE_PATTERN.matcher(phone).matches()) {
            return Result.error(ResultCode.PARAM_ERROR, "请输入正确的手机号");
        }

        String accountKey = "user:" + phone;

        // 1. 账号处于锁定期时直接拒绝，密码正确也不行
        long lockRemain = loginAttemptService.getLockRemainSeconds(accountKey);
        if (lockRemain > 0) {
            long minutes = (lockRemain + 59) / 60;
            return Result.error(ResultCode.ACCOUNT_LOCKED,
                    "登录失败次数过多，账号已锁定，请 " + minutes + " 分钟后重试");
        }

        // 2. 验证码登录
        if (StringUtils.hasText(code)) {
            Object savedCode = session.getAttribute(phone);
            Object sendTime = session.getAttribute(phone + CODE_TIME_SUFFIX);
            if (savedCode == null) {
                return Result.error(ResultCode.PARAM_ERROR, "请先点击获取验证码");
            }
            if (!(sendTime instanceof Long) || System.currentTimeMillis() - (Long) sendTime > CODE_EXPIRE_MILLIS) {
                session.removeAttribute(phone);
                session.removeAttribute(phone + CODE_TIME_SUFFIX);
                return Result.error(ResultCode.PARAM_ERROR, "验证码已过期，请重新获取");
            }
            if (!code.trim().equals(savedCode.toString())) {
                loginAttemptService.onLoginFail(accountKey);
                return Result.error(ResultCode.PASSWORD_ERROR,
                        loginAttemptService.buildFailMessage(accountKey, "验证码错误"));
            }

            User user = getByPhone(phone);
            // 手机号第一次登录，自动注册
            if (user == null) {
                user = new User();
                user.setPhone(phone);
                user.setName("用户" + phone.substring(7));
                user.setStatus(1);
                userService.save(user);
                log.info("验证码登录自动注册新用户：{}", phone);
            }
            if (Integer.valueOf(0).equals(user.getStatus())) {
                return Result.error(ResultCode.ACCOUNT_DISABLED, "账号已被禁用");
            }

            loginAttemptService.onLoginSuccess(accountKey);
            session.removeAttribute(phone);
            session.removeAttribute(phone + CODE_TIME_SUFFIX);
            session.setAttribute("user", user.getId());
            user.setPassword(null);
            return Result.success(user);
        }

        // 3. 密码登录
        if (StringUtils.hasText(password)) {
            User user = getByPhone(phone);
            if (user == null) {
                loginAttemptService.onLoginFail(accountKey);
                return Result.error(ResultCode.PASSWORD_ERROR,
                        loginAttemptService.buildFailMessage(accountKey, "该手机号还未注册，请先注册"));
            }
            if (!StringUtils.hasText(user.getPassword())) {
                return Result.error(ResultCode.PASSWORD_ERROR, "该账号未设置密码，请使用验证码登录");
            }
            if (!Md5Util.encrypt(password).equalsIgnoreCase(user.getPassword())) {
                loginAttemptService.onLoginFail(accountKey);
                return Result.error(ResultCode.PASSWORD_ERROR,
                        loginAttemptService.buildFailMessage(accountKey, "密码错误"));
            }
            if (Integer.valueOf(0).equals(user.getStatus())) {
                return Result.error(ResultCode.ACCOUNT_DISABLED, "账号已被禁用");
            }

            loginAttemptService.onLoginSuccess(accountKey);
            session.setAttribute("user", user.getId());
            log.info("用户密码登录成功：{}", phone);
            user.setPassword(null);
            return Result.success(user);
        }

        return Result.error(ResultCode.PARAM_ERROR, "请选择登录方式");
    }

    /**
     * 用户注册
     * 密码要求：不少于 8 位，同时包含大写字母、小写字母、特殊字符
     */
    @PostMapping("/register")
    public R<String> register(@RequestBody User user) {
        String phone = user.getPhone();
        String password = user.getPassword();

        if (!StringUtils.hasText(phone) || !PHONE_PATTERN.matcher(phone).matches()) {
            return R.error("请输入正确的手机号");
        }

        String pwdError = PasswordValidator.validate(password);
        if (pwdError != null) {
            return R.error(pwdError);
        }

        if (getByPhone(phone) != null) {
            return R.error("该手机号已注册，请直接登录");
        }

        if (!StringUtils.hasText(user.getName())) {
            user.setName("用户" + phone.substring(7));
        }
        user.setPassword(Md5Util.encrypt(password));
        user.setStatus(1);
        userService.save(user);
        log.info("用户注册成功：{}", phone);
        return R.success("注册成功，请登录");
    }

    /**
     * 用户退出
     */
    @PostMapping("/logout")
    public R<String> logout(HttpServletRequest request) {
        request.getSession().removeAttribute("user");
        return R.success("退出成功");
    }

    /**
     * 当前登录用户信息
     */
    @GetMapping({"/current", "/info"})
    public R<User> current(HttpServletRequest request) {
        Object id = request.getSession().getAttribute("user");
        if (id == null) {
            return R.error("NOTLOGIN");
        }
        User user = userService.getById((Long) id);
        if (user == null) {
            return R.error("NOTLOGIN");
        }
        user.setPassword(null);
        return R.success(user);
    }

    private User getByPhone(String phone) {
        return userService.getOne(new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
    }
}
