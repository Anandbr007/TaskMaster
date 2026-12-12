package com.taskmaster.controller;

import com.taskmaster.dto.ChangePasswordRequest;
import com.taskmaster.dto.UpdateProfileRequest;
import com.taskmaster.dto.UserResponse;
import com.taskmaster.model.User;
import com.taskmaster.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class UserController {
    private final UserService users;

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal User me) {
        return users.get(me.getId());
    }

    @PutMapping
    public UserResponse update(@AuthenticationPrincipal User me, @Valid @RequestBody UpdateProfileRequest req) {
        return users.update(me.getId(), req);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal User me,
                                               @Valid @RequestBody ChangePasswordRequest req) {
        users.changePassword(me.getId(), req);
        return ResponseEntity.noContent().build();
    }
}
