package com.taskmaster.controller;

import com.taskmaster.dto.NotificationResponse;
import com.taskmaster.dto.PageResponse;
import com.taskmaster.model.User;
import com.taskmaster.service.NotificationService;
import com.taskmaster.service.SseHub;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notifications;
    private final SseHub hub;

    /**
     * Real-time stream (Server-Sent Events). Browsers' EventSource cannot send headers, so this endpoint
     * additionally accepts the JWT as a {@code ?token=} query parameter.
     */
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal User me) {
        return hub.subscribe(me.getId());
    }

    @GetMapping
    public PageResponse<NotificationResponse> list(@AuthenticationPrincipal User me,
                                                   @RequestParam(defaultValue = "false") boolean unreadOnly,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return notifications.list(me.getId(), unreadOnly, page, size);
    }

    @PostMapping("/{id}/read")
    public NotificationResponse markRead(@AuthenticationPrincipal User me, @PathVariable Long id) {
        return notifications.markSeen(id, me.getId());
    }

    @PostMapping("/read-all")
    public Map<String, Integer> markAllRead(@AuthenticationPrincipal User me) {
        return Map.of("updated", notifications.markAllSeen(me.getId()));
    }
}
