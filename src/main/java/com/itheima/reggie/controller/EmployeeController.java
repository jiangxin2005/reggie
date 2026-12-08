package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.reggie.common.Md5Util;
import com.itheima.reggie.common.PasswordValidator;
import com.itheima.reggie.common.R;
import com.itheima.reggie.common.Result;
import com.itheima.reggie.common.ResultCode;
import com.itheima.reggie.entity.Employee;
import com.itheima.reggie.service.EmployeeService;
import com.itheima.reggie.service.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.regex.Pattern;

/**
 * 员工（管理端账号）登录、注册、退出
 */
@Slf4j
@RestController
@RequestMapping("/employee")
public class EmployeeController {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private LoginAttemptService loginAttemptService;

    /**
     * 员工登录
     */
    @PostMapping("/login")
    public Result<Employee> login(@RequestBody Employee employee, HttpServletRequest request) {
        String username = employee.getUsername();
        String password = employee.getPassword();

        if (!StringUtils.hasText(username)) {
            return Result.error(ResultCode.PARAM_ERROR, "请输入登录账号");
        }
        if (!StringUtils.hasText(password)) {
            return Result.error(ResultCode.PARAM_ERROR, "请输入登录密码");
        }

        String accountKey = "employee:" + username.trim();

        // 1. 先判断账号是否处于锁定期
        long lockRemain = loginAttemptService.getLockRemainSeconds(accountKey);
        if (lockRemain > 0) {
            long minutes = (lockRemain + 59) / 60;
            return Result.error(ResultCode.ACCOUNT_LOCKED,
                    "登录失败次数过多，账号已锁定，请 " + minutes + " 分钟后重试");
        }

        Employee emp = employeeService.getOne(
                new LambdaQueryWrapper<Employee>().eq(Employee::getUsername, username.trim()));

        if (emp == null) {
            loginAttemptService.onLoginFail(accountKey);
            return Result.error(ResultCode.PASSWORD_ERROR,
                    loginAttemptService.buildFailMessage(accountKey, "账号不存在"));
        }
        // 将页面提交的密码进行 MD5 加密，再与数据库中的密文比对
        if (!Md5Util.encrypt(password).equalsIgnoreCase(emp.getPassword())) {
            loginAttemptService.onLoginFail(accountKey);
            return Result.error(ResultCode.PASSWORD_ERROR,
                    loginAttemptService.buildFailMessage(accountKey, "密码错误"));
        }
        if (Integer.valueOf(0).equals(emp.getStatus())) {
            return Result.error(ResultCode.ACCOUNT_DISABLED, "账号已被禁用，请联系管理员");
        }

        // 登录成功，清除失败记录，将员工 id 存入 Session
        loginAttemptService.onLoginSuccess(accountKey);
        request.getSession().setAttribute("employee", emp.getId());
        log.info("员工登录成功，账号：{}", username);

        emp.setPassword(null);
        return Result.success(emp);
    }

    /**
     * 员工注册
     */
    @PostMapping("/register")
    public R<String> register(@RequestBody Employee employee) {
        String username = employee.getUsername();
        String password = employee.getPassword();

        if (!StringUtils.hasText(username) || username.trim().length() < 3) {
            return R.error("登录账号不能少于 3 位");
        }
        String pwdError = PasswordValidator.validate(password);
        if (pwdError != null) {
            return R.error(pwdError);
        }
        if (!StringUtils.hasText(employee.getName())) {
            return R.error("请填写员工姓名");
        }
        if (!StringUtils.hasText(employee.getPhone()) || !PHONE_PATTERN.matcher(employee.getPhone()).matches()) {
            return R.error("请输入正确的手机号");
        }

        long sameName = employeeService.count(
                new LambdaQueryWrapper<Employee>().eq(Employee::getUsername, username.trim()));
        if (sameName > 0) {
            return R.error("该登录账号已被注册");
        }
        long samePhone = employeeService.count(
                new LambdaQueryWrapper<Employee>().eq(Employee::getPhone, employee.getPhone()));
        if (samePhone > 0) {
            return R.error("该手机号已被使用");
        }

        employee.setUsername(username.trim());
        employee.setPassword(Md5Util.encrypt(password));
        employee.setStatus(1);
        if (!StringUtils.hasText(employee.getSex())) {
            employee.setSex("未知");
        }
        employeeService.save(employee);
        log.info("员工注册成功，账号：{}", username);
        return R.success("注册成功，请使用新账号登录");
    }

    /**
     * 员工退出
     */
    @PostMapping("/logout")
    public R<String> logout(HttpServletRequest request) {
        request.getSession().removeAttribute("employee");
        return R.success("退出成功");
    }

    /**
     * 获取当前登录员工信息，用于首页展示
     */
    @GetMapping("/current")
    public R<Employee> current(HttpServletRequest request) {
        Object id = request.getSession().getAttribute("employee");
        if (id == null) {
            return R.error("NOTLOGIN");
        }
        Employee emp = employeeService.getById((Long) id);
        if (emp == null) {
            return R.error("NOTLOGIN");
        }
        emp.setPassword(null);
        return R.success(emp);
    }
}
