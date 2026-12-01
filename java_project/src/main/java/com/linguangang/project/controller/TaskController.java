package com.linguangang.project.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
    public List<Task> findAll() {
        return taskRepository.findAll();
    }

    @PostMapping("/tasks")
    public void createTask(@RequestBody Task task) {
        taskRepository.insert(task);
    }
}
