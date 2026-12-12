package com.taskmaster.service;

import com.taskmaster.exception.ApiException;
import com.taskmaster.model.Task;
import com.taskmaster.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Single place for the "who may see this task" rule, shared by tasks, comments and attachments.
 * A task is visible to its creator, its assignee and every member of its team. Call inside a transaction.
 */
@Component
@RequiredArgsConstructor
public class TaskAccess {
    private final TaskRepository tasks;

    public Task require(Long taskId, Long userId) {
        Task task = tasks.findById(taskId).orElseThrow(() -> ApiException.notFound("Task not found"));
        if (!canAccess(task, userId)) {
            throw ApiException.notFound("Task not found");   // do not reveal that it exists
        }
        return task;
    }

    public boolean canAccess(Task task, Long userId) {
        if (task.getCreator().getId().equals(userId)) return true;
        if (task.getAssignee() != null && task.getAssignee().getId().equals(userId)) return true;
        return task.getTeam() != null && task.getTeam().hasMember(userId);
    }

    /** Only the creator or the owner of the task's team may delete it. */
    public boolean canDelete(Task task, Long userId) {
        return task.getCreator().getId().equals(userId)
                || (task.getTeam() != null && task.getTeam().getOwner().getId().equals(userId));
    }
}
