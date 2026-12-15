package com.linguangang.project.controller;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.linguangang.components.auth.core.SessionInfo;
import com.linguangang.project.auth.AuthInterceptor;
import com.linguangang.project.auth.MemoryAuthenticator;
import com.linguangang.project.dto.ApiResponse;
import com.linguangang.project.dto.CreateTaskRequest;
import com.linguangang.project.model.Task;
import com.linguangang.project.repository.TaskRepository;
import com.linguangang.project.service.OperationLogPublisher;
import com.linguangang.project.service.TaskListCacheService;

@RestController
@RequestMapping("/api")
public class TaskController {
    private final TaskRepository taskRepository;
    private final TaskListCacheService taskListCacheService;
    private final MemoryAuthenticator memoryAuthenticator;
    private final OperationLogPublisher operationLogPublisher;

    public TaskController(TaskRepository taskRepository, TaskListCacheService taskListCacheService,
            MemoryAuthenticator memoryAuthenticator, OperationLogPublisher operationLogPublisher) {
        this.taskRepository = taskRepository;
        this.taskListCacheService = taskListCacheService;
        this.memoryAuthenticator = memoryAuthenticator;
        this.operationLogPublisher = operationLogPublisher;
    }

    @GetMapping("/tasks")
    public ResponseEntity<ApiResponse<List<Task>>> findAll(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok(taskListCacheService.findPage(page, size)));
    }

    @GetMapping("/tasks/page")
    public ResponseEntity<ApiResponse<List<Task>>> findPage(@RequestParam int page, @RequestParam int size) {
        return ResponseEntity.ok(ApiResponse.ok(taskListCacheService.findPage(page, size)));
    }

    @GetMapping("/tasks/count")
    public ResponseEntity<ApiResponse<Integer>> count() {
        return ResponseEntity.ok(ApiResponse.ok(taskRepository.count()));
    }

    /**
     * 创建任务：属主 userId 取自会话（authSession），不信任请求体声明；status 缺省 0
     */
    @PostMapping("/tasks")
    public ResponseEntity<ApiResponse<Long>> createTask(@RequestBody CreateTaskRequest request, HttpServletRequest httpRequest) {
        if (request.title() == null || request.title().isBlank() || request.title().length() > 128) {
            throw new IllegalArgumentException("title 必填且不超过128字符");
        }
        SessionInfo session = (SessionInfo) httpRequest.getAttribute(AuthInterceptor.ATTR_SESSION);
        Long userId = memoryAuthenticator.numericIdOf(session.userId());
        if (userId == null) {
            throw new IllegalArgumentException("会话用户不在用户注册表中: " + session.userId());
        }
        int status = request.status() == null ? 0 : request.status();
        Task task = new Task(null, userId, request.title(), status, null, null, request.description());
        Long id = taskRepository.insert(task);
        taskListCacheService.evictList();
        operationLogPublisher.publish("CREATE", id, userId, request.title());
        return ResponseEntity.ok(ApiResponse.ok(id));
    }

    @PutMapping("/tasks/{id}")
    public ResponseEntity<ApiResponse<Task>> updateTask(@PathVariable Long id, @RequestBody Task task,
            HttpServletRequest httpRequest) {
        if (task.title() == null || task.title().isBlank() || task.title().length() > 128) {
            throw new IllegalArgumentException("title 必填且不超过128字符");
        }
        Task existingTask = taskRepository.findById(id);
        if (existingTask == null) {
            return ResponseEntity.notFound().build();
        }
        taskRepository.update(id, task);
        taskListCacheService.evictList();
        operationLogPublisher.publish("UPDATE", id, currentOperatorId(httpRequest), task.title());
        return ResponseEntity.ok(ApiResponse.ok(taskRepository.findById(id)));
    }

    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> deleteTask(@PathVariable Long id,
            HttpServletRequest httpRequest) {
        boolean deleted = taskRepository.deleteById(id);
        taskListCacheService.evictList();
        if (deleted) {
            operationLogPublisher.publish("DELETE", id, currentOperatorId(httpRequest), "任务已删除");
        }
        return ResponseEntity.ok(ApiResponse.ok(Collections.singletonMap("deleted", deleted)));
    }

    @GetMapping("/tasks/{id}")
    public ApiResponse<Task> findById(@PathVariable Long id) {
        return ApiResponse.ok(taskRepository.findById(id));
    }

    /**
     * 从会话解析当前操作人数字 id；映射缺失时返回 null，消息字段允许为空
     */
    private Long currentOperatorId(HttpServletRequest httpRequest) {
        SessionInfo session = (SessionInfo) httpRequest.getAttribute(AuthInterceptor.ATTR_SESSION);
        return memoryAuthenticator.numericIdOf(session.userId());
    }
}
