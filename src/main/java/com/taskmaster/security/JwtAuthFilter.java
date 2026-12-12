package com.taskmaster.security;

import com.taskmaster.repository.RevokedTokenRepository;
import com.taskmaster.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Reads the bearer token, rejects revoked ones and puts the {@link com.taskmaster.model.User} into the security
 * context. Invalid tokens simply leave the request unauthenticated; the entry point then answers 401.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);
    private static final String STREAM_PATH = "/api/notifications/stream";

    private final JwtService jwtService;
    private final UserRepository users;
    private final RevokedTokenRepository revoked;

    public JwtAuthFilter(JwtService jwtService, UserRepository users, RevokedTokenRepository revoked) {
        this.jwtService = jwtService;
        this.users = users;
        this.revoked = revoked;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = resolveToken(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Claims claims = jwtService.parse(token);
                if (!revoked.existsById(claims.getId())) {
                    users.findById(Long.valueOf(claims.getSubject())).ifPresent(user -> {
                        var auth = new UsernamePasswordAuthenticationToken(
                                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
                }
            } catch (JwtException | IllegalArgumentException e) {
                log.debug("Rejected JWT: {}", e.getMessage());
            }
        }
        chain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        // Browser EventSource cannot set headers, so the SSE endpoint (only) also accepts ?token=
        if (request.getRequestURI().endsWith(STREAM_PATH)) {
            return request.getParameter("token");
        }
        return null;
    }
}
