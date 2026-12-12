package com.taskmaster.service;

import com.taskmaster.dto.CommentRequest;
import com.taskmaster.dto.CommentResponse;
import com.taskmaster.exception.ApiException;
import com.taskmaster.model.Comment;
import com.taskmaster.model.Task;
import com.taskmaster.model.User;
import com.taskmaster.repository.CommentRepository;
import com.taskmaster.repository.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository comments;
    private final UserRepository users;
    private final TaskAccess access;
    private final NotificationService notifications;
    private final Mapper mapper;

    @Transactional
    public CommentResponse add(Long taskId, Long userId, CommentRequest req) {
        Task task = access.require(taskId, userId);
        User author = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        Comment c = new Comment();
        c.setTask(task);
        c.setAuthor(author);
        c.setContent(req.content().trim());
        comments.save(c);

        TaskNotifier.notifyParticipants(notifications, task, author, "COMMENT_ADDED", "commented on");
        return mapper.comment(c);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> list(Long taskId, Long userId) {
        access.require(taskId, userId);
        return comments.findByTaskIdOrderByCreatedAtAsc(taskId).stream().map(mapper::comment).toList();
    }
}
