package com.taskmaster.dto;

import com.taskmaster.model.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Used to create a task. {@code teamId} and {@code assigneeId} are optional. */
public record TaskRequest(@NotBlank @Size(max = 200) String title, @Size(max = 5000) String description,
                          LocalDate dueDate, TaskPriority priority, Long teamId, Long assigneeId) {}
