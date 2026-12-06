package com.linguangang.components.auth.core;

import java.util.Map;

/**
 * 登录请求：凭据集合 + 设备类型；认证方式（密码/短信/扫码）由业务侧 Authenticator 决定
 */
public record LoginRequest(Map<String, Object> credentials, String deviceType) {

}
