package com.taskmaster.repository;

import com.taskmaster.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Specifications power the dynamic filter/search/sort endpoint (see TaskSpecifications). */
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    /** Called when a member leaves/is removed so they no longer hold tasks of that team. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Task t set t.assignee = null where t.team.id = :teamId and t.assignee.id = :userId")
    int unassignInTeam(@Param("teamId") Long teamId, @Param("userId") Long userId);
}
