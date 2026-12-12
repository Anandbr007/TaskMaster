package com.taskmaster.controller;

import com.taskmaster.dto.*;
import com.taskmaster.model.User;
import com.taskmaster.service.TeamService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {
    private final TeamService teams;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamResponse create(@AuthenticationPrincipal User me, @Valid @RequestBody TeamRequest req) {
        return teams.create(me.getId(), req);
    }

    @GetMapping
    public List<TeamResponse> mine(@AuthenticationPrincipal User me) {
        return teams.listMine(me.getId());
    }

    @GetMapping("/{teamId}")
    public TeamResponse get(@AuthenticationPrincipal User me, @PathVariable Long teamId) {
        return teams.get(teamId, me.getId());
    }

    @PostMapping("/join")
    public TeamResponse join(@AuthenticationPrincipal User me, @Valid @RequestBody JoinTeamRequest req) {
        return teams.join(me.getId(), req);
    }

    @PostMapping("/{teamId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public TeamResponse invite(@AuthenticationPrincipal User me, @PathVariable Long teamId,
                               @Valid @RequestBody AddMemberRequest req) {
        return teams.addMember(teamId, me.getId(), req);
    }

    @DeleteMapping("/{teamId}/members/{userId}")
    public ResponseEntity<Void> removeMember(@AuthenticationPrincipal User me, @PathVariable Long teamId,
                                             @PathVariable Long userId) {
        teams.removeMember(teamId, me.getId(), userId);
        return ResponseEntity.noContent().build();
    }
}
