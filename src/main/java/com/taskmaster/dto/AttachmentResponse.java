package com.taskmaster.dto;

import java.time.LocalDateTime;

public record AttachmentResponse(Long id, Long taskId, String fileName, String contentType, long size,
                                 UserSummary uploadedBy, LocalDateTime createdAt) {}
