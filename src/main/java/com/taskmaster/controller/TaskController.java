package com.taskmaster.controller;

import com.taskmaster.dto.*;
import com.taskmaster.model.TaskPriority;
import com.taskmaster.model.TaskStatus;
import com.taskmaster.model.User;
import com.taskmaster.service.TaskFilter;
import com.taskmaster.service.TaskService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService tasks;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(@AuthenticationPrincipal User me, @Valid @RequestBody TaskRequest req) {
        return tasks.create(me.getId(), req);
    }

    /**
     * Lists every task visible to the caller. All parameters are optional:
     * status, priority, teamId, assigneeId, assignedToMe, q (title/description search), dueBefore, dueAfter,
     * sortBy (createdAt|updatedAt|dueDate|title|status|priority), direction (asc|desc), page, size.
     */
    @GetMapping
    public PageResponse<TaskResponse> list(
            @AuthenticationPrincipal User me,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(defaultValue = "false") boolean assignedToMe,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueBefore,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueAfter,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        TaskFilter filter = new TaskFilter(status, priority, teamId, assigneeId, assignedToMe, q, dueBefore, dueAfter);
        return tasks.list(me.getId(), filter, sortBy, direction, page, size);
    }

    /** Shortcut for "tasks assigned to me". */
    @GetMapping("/assigned-to-me")
    public PageResponse<TaskResponse> assignedToMe(
            @AuthenticationPrincipal User me,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(defaultValue = "dueDate") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        TaskFilter filter = new TaskFilter(status, null, null, null, true, null, null, null);
        return tasks.list(me.getId(), filter, sortBy, direction, page, size);
    }

    @GetMapping("/{id}")
    public TaskResponse get(@AuthenticationPrincipal User me, @PathVariable Long id) {
        return tasks.get(id, me.getId());
    }

    @PutMapping("/{id}")
    public TaskResponse update(@AuthenticationPrincipal User me, @PathVariable Long id,
                               @Valid @RequestBody TaskUpdateRequest req) {
        return tasks.update(id, me.getId(), req);
    }

    @PatchMapping("/{id}/status")
    public TaskResponse status(@AuthenticationPrincipal User me, @PathVariable Long id,
                               @Valid @RequestBody StatusRequest req) {
        return tasks.changeStatus(id, me.getId(), req.status());
    }

    /** Convenience for "mark as completed". */
    @PostMapping("/{id}/complete")
    public TaskResponse complete(@AuthenticationPrincipal User me, @PathVariable Long id) {
        return tasks.changeStatus(id, me.getId(), TaskStatus.COMPLETED);
    }

    @PatchMapping("/{id}/assignee")
    public TaskResponse assign(@AuthenticationPrincipal User me, @PathVariable Long id,
                               @RequestBody AssignRequest req) {
        return tasks.assign(id, me.getId(), req.assigneeId());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User me, @PathVariable Long id) {
        tasks.delete(id, me.getId());
        return ResponseEntity.noContent().build();
    }
}
