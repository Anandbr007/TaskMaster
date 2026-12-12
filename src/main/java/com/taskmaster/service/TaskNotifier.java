package com.taskmaster.service;

import com.taskmaster.model.Task;
import com.taskmaster.model.User;
import java.util.LinkedHashMap;
import java.util.Map;

/** Shared helper: notify a task's creator and assignee about something the actor did. */
final class TaskNotifier {
    private TaskNotifier() {}

    static void notifyParticipants(NotificationService notifications, Task task, User actor, String type,
                                   String action) {
        Map<Long, User> targets = new LinkedHashMap<>();
        targets.put(task.getCreator().getId(), task.getCreator());
        if (task.getAssignee() != null) targets.put(task.getAssignee().getId(), task.getAssignee());
        targets.remove(actor.getId());
        targets.values().forEach(u -> notifications.notify(u, type,
                TaskService.actorName(actor) + " " + action + " \"" + task.getTitle() + "\"", task.getId()));
    }
}
