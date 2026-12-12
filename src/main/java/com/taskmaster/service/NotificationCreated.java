package com.taskmaster.service;

import com.taskmaster.dto.NotificationResponse;

/** Spring application event, published inside the transaction and delivered to SSE clients after commit. */
public record NotificationCreated(Long userId, NotificationResponse payload) {}
