package com.itheima.reggie.controller;

import com.itheima.reggie.common.Result;
import com.itheima.reggie.common.ResultCode;
import com.itheima.reggie.entity.Employee;
import com.itheima.reggie.service.EmployeeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端员工信息查询
 */
@Slf4j
@RestController
@RequestMapping("/admin/employee")
public class AdminEmployeeController {

    @Autowired
    private EmployeeService employeeService;

    /**
     * 根据 ID 查询员工信息
     */
    @GetMapping("/{id}")
    public Result<Employee> getById(@PathVariable Long id) {
        Employee emp = employeeService.getById(id);
        if (emp == null) {
            return Result.error(ResultCode.PARAM_ERROR, "员工不存在");
        }
        emp.setPassword(null);
        return Result.success(emp);
    }
}
