package com.taskmaster.dto;

/** Minimal public view of a user (no email), used inside tasks, teams and comments. */
public record UserSummary(Long id, String username, String fullName) {}
