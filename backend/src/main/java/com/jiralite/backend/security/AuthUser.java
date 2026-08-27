package com.jiralite.backend.security;

import com.jiralite.backend.domain.UserRole;

public record AuthUser(
        Long id,
        UserRole role
) {

}
