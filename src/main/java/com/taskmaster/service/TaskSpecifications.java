package com.taskmaster.service;

import com.taskmaster.model.Task;
import com.taskmaster.model.TaskPriority;
import com.taskmaster.model.TaskStatus;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Composable query fragments used by the task list endpoint (filter, search). */
final class TaskSpecifications {
    private TaskSpecifications() {}

    /** Restricts results to tasks the user may see (created, assigned, or in one of their teams). */
    static Specification<Task> visibleTo(Long userId, Collection<Long> teamIds) {
        return (root, query, cb) -> {
            List<Predicate> any = new ArrayList<>();
            any.add(cb.equal(root.join("creator", JoinType.LEFT).get("id"), userId));
            any.add(cb.equal(root.join("assignee", JoinType.LEFT).get("id"), userId));
            if (!teamIds.isEmpty()) {
                any.add(root.join("team", JoinType.LEFT).get("id").in(teamIds));
            }
            return cb.or(any.toArray(new Predicate[0]));
        };
    }

    static Specification<Task> hasStatus(TaskStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Task> hasPriority(TaskPriority priority) {
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    static Specification<Task> inTeam(Long teamId) {
        return (root, query, cb) -> cb.equal(root.join("team", JoinType.LEFT).get("id"), teamId);
    }

    static Specification<Task> assignedTo(Long userId) {
        return (root, query, cb) -> cb.equal(root.join("assignee", JoinType.LEFT).get("id"), userId);
    }

    static Specification<Task> dueOnOrBefore(LocalDate date) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("dueDate"), date);
    }

    static Specification<Task> dueOnOrAfter(LocalDate date) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("dueDate"), date);
    }

    /** Case-insensitive "contains" match on title or description. LIKE wildcards in the input are escaped. */
    static Specification<Task> matches(String text) {
        String pattern = "%" + text.toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(cb.coalesce(root.<String>get("description"), "")), pattern, '\\'));
    }
}
