package com.taskmaster.dto;

import java.time.LocalDateTime;
import java.util.List;

/** {@code inviteCode} is only populated for the team owner. */
public record TeamResponse(Long id, String name, String description, UserSummary owner, String inviteCode,
                           List<UserSummary> members, LocalDateTime createdAt) {}
