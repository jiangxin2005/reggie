package com.itheima.reggie.filter;

import com.itheima.reggie.common.BaseContext;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.AntPathMatcher;

import java.io.IOException;

/**
 * 登录校验过滤器：未登录访问接口时返回 NOTLOGIN，前端据此跳转登录页
 */
@Slf4j
@WebFilter(filterName = "loginCheckFilter", urlPatterns = "/*")
public class LoginCheckFilter implements Filter {

    /** 路径匹配器，支持通配符 */
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    /** 不需要登录就能访问的接口 */
    private static final String[] ALLOW_PATHS = {
            "/employee/login",
            "/employee/register",
            "/user/login",
            "/user/register",
            "/user/sendMsg",
            "/error"
    };

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String uri = req.getRequestURI();

        try {
            // 1. 放行登录、注册等接口
            if (isAllowed(uri)) {
                chain.doFilter(request, response);
                return;
            }

            // 2. 放行静态资源（页面、js、css、图片等）
            if (isStaticResource(uri)) {
                chain.doFilter(request, response);
                return;
            }

            // 3. 已登录：管理端员工或用户端用户
            Object employeeId = req.getSession().getAttribute("employee");
            if (employeeId != null) {
                BaseContext.setCurrentId((Long) employeeId);
                chain.doFilter(request, response);
                return;
            }

            Object userId = req.getSession().getAttribute("user");
            if (userId != null) {
                BaseContext.setCurrentId((Long) userId);
                chain.doFilter(request, response);
                return;
            }

            // 4. 未登录，返回 JSON 提示
            log.info("用户未登录，拦截请求：{}", uri);
            writeNotLogin(res);
        } finally {
            // 请求结束后清理线程变量，避免线程复用造成数据错乱
            BaseContext.removeCurrentId();
        }
    }

    private boolean isAllowed(String uri) {
        for (String path : ALLOW_PATHS) {
            if (PATH_MATCHER.match(path, uri)) {
                return true;
            }
        }
        return false;
    }

    private boolean isStaticResource(String uri) {
        int dot = uri.lastIndexOf('.');
        int slash = uri.lastIndexOf('/');
        return dot > slash;
    }

    private void writeNotLogin(HttpServletResponse res) throws IOException {
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"code\":401,\"msg\":\"NOTLOGIN\",\"data\":null}");
    }
}
