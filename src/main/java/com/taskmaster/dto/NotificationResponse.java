package com.taskmaster.dto;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, String type, String message, Long taskId, boolean seen, LocalDateTime createdAt) {}
