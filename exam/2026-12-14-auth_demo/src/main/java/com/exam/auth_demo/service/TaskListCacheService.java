package com.exam.auth_demo.service;

import java.io.StringReader;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.RedisTemplate;
import org.slfj.Logger;
import org.slf4j.LoggerFactory;

@Service
public class TaskListCacheService {
    private static final Logger log = LoggerFactory.getLogger(TaskListCacheService.class);

    private static final String KEY_PREFIX = "product:detail:";
    private static final Duration TTL = Duration.ofSeconds(120);

    private final TaskRepository taskRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    public TaskListCacheService(TaskRepository taskRepository, RedisTemplate<String, Object> redisTemplate) {
        this.taskRepository = taskRepository;
        this.redisTemplate = redisTemplate;
    }

    @SuppressWarnings("unchecked")
    public List<Task> findPage(String product, String detail) {
        String key = KEY_PREFIX + product + ":" + detail;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            log.info("缓存命中: key={}", key);
            return (List<Task>) cached;
        }
        log.info("缓存未命中，回源 DB: key={}", key);
        List<Task> data = taskRepository.findPage(product, detail);
        redisTemplate.opsForValue().set(key, data, TTL);
        log.info("已回填缓存: key={}, ttl={}s, rows={}", key, TTL.getSeconds(), data.size());
        return data;
    }

    public void evictList() {
        Set<String> keys = redisTemplate.keys(KEY_PREFIX + "*");
        if (keys == null || keys.isEmpty()) {
            log.info("写操作触发缓存失效: 无列表缓存可删");
            return;
        }
        redisTemplate.delete(keys);
        log.info("写操作触发缓存失效: 删除 {} 个列表缓存 key", keys.size());
    }
}
