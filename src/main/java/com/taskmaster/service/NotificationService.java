package com.taskmaster.service;

import com.taskmaster.dto.NotificationResponse;
import com.taskmaster.dto.PageResponse;
import com.taskmaster.exception.ApiException;
import com.taskmaster.model.Notification;
import com.taskmaster.model.User;
import com.taskmaster.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persists notifications (so offline users see them later) and triggers the live SSE push. */
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository repo;
    private final ApplicationEventPublisher publisher;
    private final Mapper mapper;

    @Transactional
    public void notify(User target, String type, String message, Long taskId) {
        Notification n = new Notification();
        n.setUser(target);
        n.setType(type);
        n.setMessage(message.length() > 500 ? message.substring(0, 497) + "..." : message);
        n.setTaskId(taskId);
        repo.save(n);
        publisher.publishEvent(new NotificationCreated(target.getId(), mapper.notification(n)));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, boolean unreadOnly, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<Notification> result = unreadOnly
                ? repo.findByUserIdAndSeenFalseOrderByCreatedAtDesc(userId, pr)
                : repo.findByUserIdOrderByCreatedAtDesc(userId, pr);
        return PageResponse.of(result.map(mapper::notification));
    }

    @Transactional
    public NotificationResponse markSeen(Long notificationId, Long userId) {
        Notification n = repo.findById(notificationId)
                .filter(x -> x.getUser().getId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        n.setSeen(true);
        return mapper.notification(n);
    }

    @Transactional
    public int markAllSeen(Long userId) {
        int count = 0;
        for (Notification n : repo.findByUserIdAndSeenFalseOrderByCreatedAtDesc(userId, PageRequest.of(0, 1000))) {
            n.setSeen(true);
            count++;
        }
        return count;
    }
}
