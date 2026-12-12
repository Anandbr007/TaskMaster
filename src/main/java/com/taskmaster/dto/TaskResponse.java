package com.taskmaster.dto;

import com.taskmaster.model.TaskPriority;
import com.taskmaster.model.TaskStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TaskResponse(Long id, String title, String description, TaskStatus status, TaskPriority priority,
                           LocalDate dueDate, boolean overdue, Long teamId, String teamName, UserSummary creator,
                           UserSummary assignee, LocalDateTime createdAt, LocalDateTime updatedAt) {}
