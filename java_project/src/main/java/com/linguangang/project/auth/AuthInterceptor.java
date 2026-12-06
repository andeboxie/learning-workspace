package com.linguangang.project.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.linguangang.components.auth.core.AuthFacade;
import com.linguangang.components.auth.core.SessionInfo;
import com.linguangang.components.auth.core.exception.InvalidTokenException;

/**
 * 认证拦截器：从 Authorization: Bearer 提取 token 交组件校验（内含滑动续期），
 * 会话信息挂 request attribute 供控制器读取；preHandle 抛出的异常会进入全局异常处理
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    /**
     * request attribute 键：控制器可通过 request.getAttribute 取会话视图
     */
    public static final String ATTR_SESSION = "authSession";

    private final AuthFacade authFacade;

    public AuthInterceptor(AuthFacade authFacade) {
        this.authFacade = authFacade;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new InvalidTokenException("缺少 Authorization: Bearer 头");
        }
        String token = authorization.substring(7).trim();
        SessionInfo session = authFacade.validate(token);
        request.setAttribute(ATTR_SESSION, session);
        return true;
    }
}