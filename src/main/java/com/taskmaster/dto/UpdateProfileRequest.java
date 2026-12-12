package com.taskmaster.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** Fields left null are not changed. */
public record UpdateProfileRequest(@Size(max = 100) String fullName, @Email @Size(max = 120) String email) {}
