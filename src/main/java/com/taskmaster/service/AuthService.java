package com.taskmaster.service;

import com.taskmaster.dto.*;
import com.taskmaster.exception.ApiException;
import com.taskmaster.model.RevokedToken;
import com.taskmaster.model.User;
import com.taskmaster.repository.RevokedTokenRepository;
import com.taskmaster.repository.UserRepository;
import com.taskmaster.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final RevokedTokenRepository revoked;
    private final Mapper mapper;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String username = req.username().trim().toLowerCase();
        String email = req.email().trim().toLowerCase();
        if (users.existsByUsername(username)) throw ApiException.conflict("Username is already taken");
        if (users.existsByEmail(email)) throw ApiException.conflict("Email is already registered");

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(req.fullName() == null ? null : req.fullName().trim());
        user.setPasswordHash(encoder.encode(req.password()));
        return tokenFor(users.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String id = req.identifier().trim().toLowerCase();
        User user = users.findByUsername(id).or(() -> users.findByEmail(id)).orElse(null);
        // Same message for unknown user and wrong password so accounts cannot be enumerated
        if (user == null || !encoder.matches(req.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid credentials");
        }
        return tokenFor(user);
    }

    /** Revokes the presented token until its natural expiry. */
    @Transactional
    public void logout(String token) {
        try {
            Claims claims = jwt.parse(token);
            LocalDateTime expiry = LocalDateTime.ofInstant(claims.getExpiration().toInstant(), ZoneId.systemDefault());
            revoked.save(new RevokedToken(claims.getId(), expiry));
            revoked.deleteByExpiresAtBefore(LocalDateTime.now());   // housekeeping
        } catch (JwtException | IllegalArgumentException e) {
            throw ApiException.unauthorized("Invalid token");
        }
    }

    private AuthResponse tokenFor(User user) {
        return new AuthResponse(jwt.generate(user), "Bearer", jwt.expiresInSeconds(), mapper.user(user));
    }
}
