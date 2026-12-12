package com.taskmaster.service;

import com.taskmaster.dto.*;
import com.taskmaster.model.*;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/** Entity to DTO conversion. Must be called inside a transaction because associations are lazy. */
@Component
public class Mapper {

    public UserResponse user(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getFullName(), u.getCreatedAt());
    }

    public UserSummary summary(User u) {
        return u == null ? null : new UserSummary(u.getId(), u.getUsername(), u.getFullName());
    }

    public TeamResponse team(Team t, Long viewerId) {
        List<UserSummary> members = t.getMembers().stream()
                .sorted(Comparator.comparing(User::getUsername))
                .map(this::summary).toList();
        String code = t.getOwner().getId().equals(viewerId) ? t.getInviteCode() : null;
        return new TeamResponse(t.getId(), t.getName(), t.getDescription(), summary(t.getOwner()), code, members,
                t.getCreatedAt());
    }

    public TaskResponse task(Task t) {
        boolean overdue = t.getDueDate() != null && t.getStatus() != TaskStatus.COMPLETED
                && t.getDueDate().isBefore(LocalDate.now());
        Team team = t.getTeam();
        return new TaskResponse(t.getId(), t.getTitle(), t.getDescription(), t.getStatus(), t.getPriority(),
                t.getDueDate(), overdue, team == null ? null : team.getId(), team == null ? null : team.getName(),
                summary(t.getCreator()), summary(t.getAssignee()), t.getCreatedAt(), t.getUpdatedAt());
    }

    public CommentResponse comment(Comment c) {
        return new CommentResponse(c.getId(), c.getTask().getId(), summary(c.getAuthor()), c.getContent(),
                c.getCreatedAt());
    }

    public AttachmentResponse attachment(Attachment a) {
        return new AttachmentResponse(a.getId(), a.getTask().getId(), a.getFileName(), a.getContentType(),
                a.getSize(), summary(a.getUploader()), a.getCreatedAt());
    }

    public NotificationResponse notification(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getMessage(), n.getTaskId(), n.isSeen(),
                n.getCreatedAt());
    }
}
