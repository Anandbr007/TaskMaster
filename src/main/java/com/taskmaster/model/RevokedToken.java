package com.taskmaster.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** JWT ids ("jti") invalidated by logout. Rows can be purged once the token would have expired anyway. */
@Entity
@Table(name = "revoked_tokens")
@Getter @Setter @NoArgsConstructor
public class RevokedToken {
    @Id
    private String jti;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    public RevokedToken(String jti, LocalDateTime expiresAt) {
        this.jti = jti;
        this.expiresAt = expiresAt;
    }
}
