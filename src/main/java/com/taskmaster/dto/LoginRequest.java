package com.taskmaster.dto;

import jakarta.validation.constraints.NotBlank;

/** {@code identifier} is either the username or the email address. */
public record LoginRequest(@NotBlank String identifier, @NotBlank String password) {}
