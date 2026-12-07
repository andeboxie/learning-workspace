package com.exam.auth_demo.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 受保护 CRUD：内存 Map 存笔记，请求先过拦截器才可达
 */
@RestController
@RequestMapping("/api/notes")
public class NoteController {

    /** 内存存储：id -> 内容 */
    private final Map<Long, String> notes = new ConcurrentHashMap<>();
    private final AtomicLong idGen = new AtomicLong();

    /** 创建/更新请求体 */
    public record NoteInput(String content) {
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        List<Map<String, Object>> result = new ArrayList<>();
        notes.forEach((id, content) -> result.add(Map.of("id", id, "content", content)));
        return result;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable Long id) {
        String content = notes.get(id);
        if (content == null) {
            return ResponseEntity.status(404).body(Map.of("message", "笔记不存在"));
        }
        return ResponseEntity.ok(Map.of("id", id, "content", content));
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody NoteInput input) {
        long id = idGen.incrementAndGet();
        notes.put(id, input.content());
        return Map.of("id", id, "content", input.content());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody NoteInput input) {
        if (!notes.containsKey(id)) {
            return ResponseEntity.status(404).body(Map.of("message", "笔记不存在"));
        }
        notes.put(id, input.content());
        return ResponseEntity.ok(Map.of("id", id, "content", input.content()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (notes.remove(id) == null) {
            return ResponseEntity.status(404).body(Map.of("message", "笔记不存在"));
        }
        return ResponseEntity.noContent().build();
    }
}
