package com.jiralite.backend.dto;


import com.jiralite.backend.domain.User;
import com.jiralite.backend.domain.UserRole;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;


@Getter
@Builder
public class UserResponse {
    private Long id;
    private String loginId;
    private String email;
    private String name;
    private UserRole role;
    private LocalDateTime createdAt;

    public static UserResponse from(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .loginId(user.getLoginId())
                .email(user.getEmail())
                .name(user.getName())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
