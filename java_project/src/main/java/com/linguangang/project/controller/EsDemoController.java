package com.linguangang.project.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.linguangang.project.dto.ApiResponse;
import com.linguangang.project.model.TaskDoc;
import com.linguangang.project.repository.TaskSearchRepository;

/**
 * ES 基础 demo 接口（12-22）：写文档、按 id 查。
 * 受 /api/** 鉴权保护，与 tasks 一致。
 */
@RestController
@RequestMapping("/api/es")
public class EsDemoController {

    private final TaskSearchRepository repository;

    public EsDemoController(TaskSearchRepository repository) {
        this.repository = repository;
    }

    /** 写文档：body 传 {id, title, content}，createdAt 由服务端取当前时间 */
    @PostMapping("/docs")
    public ResponseEntity<ApiResponse<TaskDoc>> save(@RequestBody TaskDoc doc) {
        TaskDoc toSave = new TaskDoc(doc.id(), doc.title(), doc.content(), LocalDateTime.now());
        TaskDoc saved = repository.save(toSave);
        return ResponseEntity.ok(ApiResponse.ok(saved));
    }

    /** 按 id 查文档 */
    @GetMapping("/docs/{id}")
    public ResponseEntity<ApiResponse<TaskDoc>> findById(@PathVariable Long id) {
        return repository.findById(id)
                .map(doc -> ResponseEntity.ok(ApiResponse.ok(doc)))
                .orElseGet(() -> ResponseEntity.ok(ApiResponse.ok(null)));
    }

    /** 按 title 关键词全文搜索（12-23）：match 分词匹配，返回命中列表 */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<TaskDoc>>> search(@RequestParam String title) {
        List<TaskDoc> list = repository.findByTitle(title);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }
}