package com.taskmaster.dto;

import jakarta.validation.constraints.NotBlank;

/** Username or email of the person to invite. */
public record AddMemberRequest(@NotBlank String identifier) {}
