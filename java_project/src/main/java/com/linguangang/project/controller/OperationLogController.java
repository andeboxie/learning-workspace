package com.linguangang.project.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.linguangang.project.dto.ApiResponse;
import com.linguangang.project.model.OperationLog;
import com.linguangang.project.repository.OperationLogRepository;

/**
 * 操作日志查询接口（12-19）：展示 MQ 消费者落库的 operation_log 数据。
 * 受 /api/** 鉴权保护，与 tasks 一致。
 * 不做缓存：日志由消费者直写表（绕过缓存层），缓存会脏，直接查 DB 每次翻页。
 */
@RestController
@RequestMapping("/api")
public class OperationLogController {
    private final OperationLogRepository operationLogRepository;

    public OperationLogController(OperationLogRepository operationLogRepository) {
        this.operationLogRepository = operationLogRepository;
    }

    @GetMapping("/operation-logs")
    public ResponseEntity<ApiResponse<List<OperationLog>>> findPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok(operationLogRepository.findPage(page, size)));
    }

    @GetMapping("/operation-logs/count")
    public ResponseEntity<ApiResponse<Integer>> count() {
        return ResponseEntity.ok(ApiResponse.ok(operationLogRepository.count()));
    }
}