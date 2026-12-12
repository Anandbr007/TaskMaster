package com.taskmaster.dto;

/** A null {@code assigneeId} unassigns the task. */
public record AssignRequest(Long assigneeId) {}
