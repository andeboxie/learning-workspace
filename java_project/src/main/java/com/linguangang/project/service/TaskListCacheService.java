package com.linguangang.project.service;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.linguangang.project.model.Task;
import com.linguangang.project.repository.TaskRepository;

/**
 * 任务列表缓存（cache-aside 模式）：
 * 读 = 先查缓存，未命中回源 DB 再回填；写 = 全量失效列表缓存
 */
@Service
public class TaskListCacheService {
    private static final Logger log = LoggerFactory.getLogger(TaskListCacheService.class);

    // 缓存 key 前缀与 TTL：12-09 讲失效策略时升级为配置化
    private static final String KEY_PREFIX = "task:page:";
    private static final Duration TTL = Duration.ofSeconds(300);

    private final TaskRepository taskRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    public TaskListCacheService(TaskRepository taskRepository, RedisTemplate<String, Object> redisTemplate) {
        this.taskRepository = taskRepository;
        this.redisTemplate = redisTemplate;
    }

    @SuppressWarnings("unchecked")
    public List<Task> findPage(int page, int size) {
        String key = KEY_PREFIX + page + ":" + size;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            log.info("缓存命中: key={}", key);
            return (List<Task>) cached;
        }
        log.info("缓存未命中，回源 DB: key={}", key);
        List<Task> data = taskRepository.findPage(page, size);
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