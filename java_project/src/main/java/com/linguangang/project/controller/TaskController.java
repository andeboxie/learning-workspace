package com.linguangang.project.controller;

import java.util.List;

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

import com.linguangang.project.model.Task;
import com.linguangang.project.repository.TaskRepository;

@RestController
@RequestMapping("/api")
public class TaskController {
    private final TaskRepository taskRepository;

    public TaskController(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @GetMapping("/tasks")
    public ResponseEntity<List<Task>> findAll() {
        return ResponseEntity.ok(taskRepository.findPage(0, 10));
    }

    @GetMapping("/tasks/page")
    public ResponseEntity<List<Task>> findPage(@RequestParam int page, @RequestParam int size) {
        return ResponseEntity.ok(taskRepository.findPage(page, size));
    }

    @GetMapping("/tasks/count")
    public ResponseEntity<Integer> count() {
        return ResponseEntity.ok(taskRepository.count());
    }

    @PostMapping("/tasks")
    public ResponseEntity<Long> createTask(@RequestBody Task task) {
        if (task.title() == null || task.title().isBlank() || task.title().length() > 128) {
            throw new IllegalArgumentException("title 必填且不超过128字符");
        }
        return ResponseEntity.ok(taskRepository.insert(task));
    }

    @PutMapping("/tasks/{id}")
    public ResponseEntity<Void> updateTask(@PathVariable Long id, @RequestBody Task task) {
        if (task.title() == null || task.title().isBlank() || task.title().length() > 128) {
            throw new IllegalArgumentException("title 必填且不超过128字符");
        }
        Task existingTask = taskRepository.findById(id);
        if (existingTask == null) {
            throw new IllegalArgumentException("任务不存在");
        }
        taskRepository.update(task);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id) {
        taskRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/tasks/{id}")
    public Task findById(@PathVariable Long id) {
        return taskRepository.findById(id);
    }
}
