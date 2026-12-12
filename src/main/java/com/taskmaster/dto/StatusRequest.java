package com.taskmaster.dto;

import com.taskmaster.model.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull TaskStatus status) {}
