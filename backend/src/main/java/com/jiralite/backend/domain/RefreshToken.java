package com.jiralite.backend.domain;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class RefreshToken {
    private Long id;
    private Long userId;
    private String tokenHash;
    private UUID familyId;
    private LocalDateTime expiresAt;
    private LocalDateTime usedAt;
    private LocalDateTime revokedAt;
    private LocalDateTime createdAt;
    private boolean expired;
}
