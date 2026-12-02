package com.linguangang.project.model;

import java.time.LocalDateTime;

public record Task(Long id, Long userId, String title, Integer status, LocalDateTime createdAt, LocalDateTime updatedAt,
        String description) {

}
