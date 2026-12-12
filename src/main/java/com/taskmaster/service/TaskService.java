package com.taskmaster.service;

import com.taskmaster.dto.*;
import com.taskmaster.exception.ApiException;
import com.taskmaster.model.*;
import com.taskmaster.repository.CommentRepository;
import com.taskmaster.repository.TaskRepository;
import com.taskmaster.repository.TeamRepository;
import com.taskmaster.repository.UserRepository;
import java.time.LocalDate;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class TaskService {
    /** Whitelist of sortable fields so clients cannot sort by arbitrary properties. */
    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "updatedAt", "dueDate", "title", "status", "priority");

    private final TaskRepository tasks;
    private final UserRepository users;
    private final TeamRepository teams;
    private final CommentRepository comments;
    private final TaskAccess access;
    private final AttachmentService attachments;
    private final NotificationService notifications;
    private final Mapper mapper;

    @Transactional
    public TaskResponse create(Long userId, TaskRequest req) {
        User me = loadUser(userId);
        if (req.dueDate() != null && req.dueDate().isBefore(LocalDate.now())) {
            throw ApiException.badRequest("dueDate cannot be in the past");
        }
        Task task = new Task();
        task.setTitle(req.title().trim());
        task.setDescription(blankToNull(req.description()));
        task.setDueDate(req.dueDate());
        task.setPriority(req.priority() == null ? TaskPriority.MEDIUM : req.priority());
        task.setCreator(me);
        if (req.teamId() != null) {
            Team team = teams.findById(req.teamId()).filter(t -> t.hasMember(userId))
                    .orElseThrow(() -> ApiException.badRequest("Team not found or you are not a member"));
            task.setTeam(team);
        }
        User assignee = req.assigneeId() == null ? null : resolveAssignee(task, me, req.assigneeId());
        task.setAssignee(assignee);
        tasks.save(task);
        notifyAssigned(task, assignee, me);
        return mapper.task(task);
    }

    @Transactional(readOnly = true)
    public TaskResponse get(Long taskId, Long userId) {
        return mapper.task(access.require(taskId, userId));
    }

    @Transactional(readOnly = true)
    public PageResponse<TaskResponse> list(Long userId, TaskFilter f, String sortBy, String direction,
                                           int page, int size) {
        if (!SORT_FIELDS.contains(sortBy)) {
            throw ApiException.badRequest("sortBy must be one of " + SORT_FIELDS);
        }
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC
                : "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : null;
        if (dir == null) throw ApiException.badRequest("direction must be asc or desc");

        Specification<Task> spec = TaskSpecifications.visibleTo(userId, teams.findIdsByMember(userId));
        if (f.status() != null) spec = spec.and(TaskSpecifications.hasStatus(f.status()));
        if (f.priority() != null) spec = spec.and(TaskSpecifications.hasPriority(f.priority()));
        if (f.teamId() != null) spec = spec.and(TaskSpecifications.inTeam(f.teamId()));
        if (f.assignedToMe()) spec = spec.and(TaskSpecifications.assignedTo(userId));
        else if (f.assigneeId() != null) spec = spec.and(TaskSpecifications.assignedTo(f.assigneeId()));
        if (f.dueBefore() != null) spec = spec.and(TaskSpecifications.dueOnOrBefore(f.dueBefore()));
        if (f.dueAfter() != null) spec = spec.and(TaskSpecifications.dueOnOrAfter(f.dueAfter()));
        if (StringUtils.hasText(f.q())) spec = spec.and(TaskSpecifications.matches(f.q().trim()));

        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortBy).and(Sort.by(Sort.Direction.ASC, "id")));   // id = stable paging
        Page<Task> result = tasks.findAll(spec, pr);
        return PageResponse.of(result.map(mapper::task));
    }

    @Transactional
    public TaskResponse update(Long taskId, Long userId, TaskUpdateRequest req) {
        Task task = access.require(taskId, userId);
        task.setTitle(req.title().trim());
        task.setDescription(blankToNull(req.description()));
        task.setDueDate(req.dueDate());
        if (req.priority() != null) task.setPriority(req.priority());
        notifyParticipants(task, loadUser(userId), "TASK_UPDATED", "updated task");
        return mapper.task(task);
    }

    @Transactional
    public TaskResponse changeStatus(Long taskId, Long userId, TaskStatus status) {
        Task task = access.require(taskId, userId);
        if (task.getStatus() != status) {
            task.setStatus(status);
            boolean done = status == TaskStatus.COMPLETED;
            notifyParticipants(task, loadUser(userId), done ? "TASK_COMPLETED" : "TASK_UPDATED",
                    done ? "completed task" : "changed status to " + status + " on task");
        }
        return mapper.task(task);
    }

    @Transactional
    public TaskResponse assign(Long taskId, Long userId, Long assigneeId) {
        Task task = access.require(taskId, userId);
        User me = loadUser(userId);
        User assignee = assigneeId == null ? null : resolveAssignee(task, me, assigneeId);
        task.setAssignee(assignee);
        notifyAssigned(task, assignee, me);
        return mapper.task(task);
    }

    @Transactional
    public void delete(Long taskId, Long userId) {
        Task task = access.require(taskId, userId);
        if (!access.canDelete(task, userId)) {
            throw ApiException.forbidden("Only the task creator or the team owner can delete a task");
        }
        comments.deleteByTaskId(taskId);
        attachments.deleteAllForTask(task);
        tasks.delete(task);
    }

    // ---- helpers ---------------------------------------------------------------------------------------------

    /** Assigning to yourself is always allowed; assigning to someone else needs a team and a team member. */
    private User resolveAssignee(Task task, User actor, Long assigneeId) {
        if (assigneeId.equals(actor.getId())) return actor;
        Team team = task.getTeam();
        if (team == null) {
            throw ApiException.badRequest("Tasks can only be assigned to other users inside a team");
        }
        if (!team.hasMember(assigneeId)) {
            throw ApiException.badRequest("Assignee must be a member of the team");
        }
        return loadUser(assigneeId);
    }

    private void notifyAssigned(Task task, User assignee, User actor) {
        if (assignee != null && !assignee.getId().equals(actor.getId())) {
            notifications.notify(assignee, "TASK_ASSIGNED",
                    actorName(actor) + " assigned you task \"" + task.getTitle() + "\"", task.getId());
        }
    }

    /** Tells the creator and the assignee (except the person who did it) what happened. */
    private void notifyParticipants(Task task, User actor, String type, String action) {
        TaskNotifier.notifyParticipants(notifications, task, actor, type, action);
    }

    static String actorName(User u) {
        return StringUtils.hasText(u.getFullName()) ? u.getFullName() : u.getUsername();
    }

    private User loadUser(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private static String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
