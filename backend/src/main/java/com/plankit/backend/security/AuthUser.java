package com.plankit.backend.security;

import com.plankit.backend.domain.UserRole;

public record AuthUser(
        Long id,
        UserRole role
) {

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
