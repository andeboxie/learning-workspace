package com.exam.auth_demo.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.linguangang.components.auth.core.AuthFacade;
import com.linguangang.components.auth.core.SessionInfo;
import com.linguangang.components.auth.core.exception.InvalidTokenException;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = request.getHeader("X-User-Token");
        if (token == null) {
            throw new InvalidTokenException("缺少 X-User-Token 头");
        }
        token = token.trim();
        SessionInfo session = authFacade.validate(token);
        request.setAttribute(ATTR_SESSION, session);
        return true;
    }
}
