package com.exam.auth_demo.token;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * 内存 token 存储：demo 版 TokenStore，token -> userId
 */
@Component
public class TokenStore {

    /** 线程安全选型：拦截器与登录接口在不同请求线程并发读写 */
    private final Map<String, String> store = new ConcurrentHashMap<>();

    public void save(String token, String userId) {
        store.put(token, userId);
    }

    public String getUserId(String token) {
        return store.get(token);
    }

    public void remove(String token) {
        store.remove(token);
    }
}