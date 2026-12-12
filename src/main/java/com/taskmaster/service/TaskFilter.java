package com.taskmaster.service;

import com.taskmaster.model.TaskPriority;
import com.taskmaster.model.TaskStatus;
import java.time.LocalDate;

/** Optional criteria for listing tasks; null means "do not filter on this". */
public record TaskFilter(TaskStatus status, TaskPriority priority, Long teamId, Long assigneeId,
                         boolean assignedToMe, String q, LocalDate dueBefore, LocalDate dueAfter) {}
