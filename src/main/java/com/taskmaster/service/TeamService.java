package com.taskmaster.service;

import com.taskmaster.dto.*;
import com.taskmaster.exception.ApiException;
import com.taskmaster.model.Team;
import com.taskmaster.model.User;
import com.taskmaster.repository.TaskRepository;
import com.taskmaster.repository.TeamRepository;
import com.taskmaster.repository.UserRepository;
import java.security.SecureRandom;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TeamService {
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // no look-alike characters
    private final SecureRandom random = new SecureRandom();

    private final TeamRepository teams;
    private final UserRepository users;
    private final TaskRepository tasks;
    private final NotificationService notifications;
    private final Mapper mapper;

    @Transactional
    public TeamResponse create(Long userId, TeamRequest req) {
        User owner = loadUser(userId);
        Team team = new Team();
        team.setName(req.name().trim());
        team.setDescription(req.description());
        team.setOwner(owner);
        team.setInviteCode(newInviteCode());
        team.getMembers().add(owner);
        return mapper.team(teams.save(team), userId);
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> listMine(Long userId) {
        return teams.findByMember(userId).stream().map(t -> mapper.team(t, userId)).toList();
    }

    @Transactional(readOnly = true)
    public TeamResponse get(Long teamId, Long userId) {
        return mapper.team(requireMember(teamId, userId), userId);
    }

    /** The owner invites a registered user by username or email. */
    @Transactional
    public TeamResponse addMember(Long teamId, Long requesterId, AddMemberRequest req) {
        Team team = requireMember(teamId, requesterId);
        requireOwner(team, requesterId);
        String id = req.identifier().trim().toLowerCase();
        User invitee = users.findByUsername(id).or(() -> users.findByEmail(id))
                .orElseThrow(() -> ApiException.notFound("No user found with that username or email"));
        if (team.hasMember(invitee.getId())) throw ApiException.conflict("User is already a member");
        team.getMembers().add(invitee);
        notifications.notify(invitee, "TEAM_INVITE",
                "You were added to team \"" + team.getName() + "\"", null);
        return mapper.team(team, requesterId);
    }

    /** Self-service joining with the team's invite code. */
    @Transactional
    public TeamResponse join(Long userId, JoinTeamRequest req) {
        Team team = teams.findByInviteCode(req.inviteCode().trim().toUpperCase())
                .orElseThrow(() -> ApiException.notFound("Invalid invite code"));
        if (team.hasMember(userId)) throw ApiException.conflict("You are already a member of this team");
        User user = loadUser(userId);
        team.getMembers().add(user);
        notifications.notify(team.getOwner(), "TEAM_JOINED",
                user.getUsername() + " joined team \"" + team.getName() + "\"", null);
        return mapper.team(team, userId);
    }

    /** The owner can remove anyone; members can remove themselves (leave). The owner cannot leave. */
    @Transactional
    public void removeMember(Long teamId, Long requesterId, Long memberId) {
        Team team = requireMember(teamId, requesterId);
        boolean self = requesterId.equals(memberId);
        if (!self) requireOwner(team, requesterId);
        if (team.getOwner().getId().equals(memberId)) {
            throw ApiException.badRequest("The team owner cannot be removed");
        }
        if (!team.hasMember(memberId)) throw ApiException.notFound("User is not a member of this team");
        team.getMembers().removeIf(m -> m.getId().equals(memberId));
        tasks.unassignInTeam(teamId, memberId);
    }

    /** Loads the team only if the user is a member; otherwise behaves as if it does not exist. */
    Team requireMember(Long teamId, Long userId) {
        Team team = teams.findById(teamId).orElseThrow(() -> ApiException.notFound("Team not found"));
        if (!team.hasMember(userId)) throw ApiException.notFound("Team not found");
        return team;
    }

    private void requireOwner(Team team, Long userId) {
        if (!team.getOwner().getId().equals(userId)) throw ApiException.forbidden("Only the team owner can do this");
    }

    private User loadUser(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private String newInviteCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(10);
            for (int i = 0; i < 10; i++) sb.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
            code = sb.toString();
        } while (teams.findByInviteCode(code).isPresent());
        return code;
    }
}
