package com.itheima.reggie;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 启动类
 * @ServletComponentScan 用于扫描 @WebFilter 标注的过滤器
 * @EnableScheduling 用于定时清理登录失败记录
 */
@Slf4j
@SpringBootApplication
@ServletComponentScan
@EnableScheduling
public class ReggieApplication {
    public static void main(String[] args) {
        SpringApplication.run(ReggieApplication.class, args);
        log.info("瑞吉外卖项目启动成功，管理端：http://localhost:8080/backend/page/login/login.html");
        log.info("用户端：http://localhost:8080/front/page/login.html");
    }
}
