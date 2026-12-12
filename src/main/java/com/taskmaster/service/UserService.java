package com.taskmaster.service;

import com.taskmaster.dto.ChangePasswordRequest;
import com.taskmaster.dto.UpdateProfileRequest;
import com.taskmaster.dto.UserResponse;
import com.taskmaster.exception.ApiException;
import com.taskmaster.model.User;
import com.taskmaster.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Mapper mapper;

    @Transactional(readOnly = true)
    public UserResponse get(Long userId) {
        return mapper.user(load(userId));
    }

    @Transactional
    public UserResponse update(Long userId, UpdateProfileRequest req) {
        User user = load(userId);
        if (req.fullName() != null) {
            user.setFullName(req.fullName().trim());
        }
        if (req.email() != null) {
            String email = req.email().trim().toLowerCase();
            if (!email.equals(user.getEmail())) {
                if (users.existsByEmail(email)) throw ApiException.conflict("Email is already registered");
                user.setEmail(email);
            }
        }
        return mapper.user(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = load(userId);
        if (!encoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect");
        }
        user.setPasswordHash(encoder.encode(req.newPassword()));
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }
}
