package com.example.shop.web;

import com.example.shop.common.BusinessException;
import com.example.shop.security.SessionConst;
import com.example.shop.security.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 默认拒绝：除白名单外所有 /api 接口都要求已登录；
 * /api/admin/** 额外要求 ADMIN 角色。仅前端隐藏入口不算访问控制（R-02）。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String CURRENT_USER = "CURRENT_USER";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        HttpSession session = request.getSession(false);
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute(SessionConst.USER);

        if (user == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        if (request.getRequestURI().startsWith("/api/admin") && !user.isAdmin()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "无权限访问该资源");
        }

        request.setAttribute(CURRENT_USER, user);
        return true;
    }
}
