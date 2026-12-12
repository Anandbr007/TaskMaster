package com.taskmaster.repository;

import com.taskmaster.model.Team;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeamRepository extends JpaRepository<Team, Long> {
    Optional<Team> findByInviteCode(String inviteCode);

    @Query("select t from Team t join t.members m where m.id = :userId order by t.name")
    List<Team> findByMember(@Param("userId") Long userId);

    @Query("select t.id from Team t join t.members m where m.id = :userId")
    List<Long> findIdsByMember(@Param("userId") Long userId);
}
