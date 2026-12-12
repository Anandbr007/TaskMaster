package com.taskmaster.controller;

import com.taskmaster.dto.CommentRequest;
import com.taskmaster.dto.CommentResponse;
import com.taskmaster.model.User;
import com.taskmaster.service.CommentService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks/{taskId}/comments")
@RequiredArgsConstructor
public class CommentController {
    private final CommentService comments;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse add(@AuthenticationPrincipal User me, @PathVariable Long taskId,
                               @Valid @RequestBody CommentRequest req) {
        return comments.add(taskId, me.getId(), req);
    }

    @GetMapping
    public List<CommentResponse> list(@AuthenticationPrincipal User me, @PathVariable Long taskId) {
        return comments.list(taskId, me.getId());
    }
}
