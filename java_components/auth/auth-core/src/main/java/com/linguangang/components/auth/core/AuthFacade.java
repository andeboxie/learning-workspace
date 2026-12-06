package com.linguangang.components.auth.core;

/**
 * 登录会话门面：编排认证到会话全流程；精简版仅 login/validate/logout，kickOut/listSessions 留迭代 2
 */
public interface AuthFacade {

    LoginResult login(LoginRequest request);

    /**
     * 校验 + 滑动续期；失败抛 InvalidTokenException / TokenExpiredException
     */
    SessionInfo validate(String token);

    /**
     * 登出；幂等：token 不存在也正常返回
     */
    void logout(String token);
}