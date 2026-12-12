package com.taskmaster.dto;

import com.taskmaster.model.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Full replacement of the editable fields (PUT). Status and assignee have their own endpoints. */
public record TaskUpdateRequest(@NotBlank @Size(max = 200) String title, @Size(max = 5000) String description,
                                LocalDate dueDate, TaskPriority priority) {}
