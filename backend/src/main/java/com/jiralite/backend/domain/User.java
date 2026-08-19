package com.jiralite.backend.domain;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class User {
    private Long id;
    private String loginId;
    private String email;
    private String password;
    private String name;
    private UserRole role;
    private LocalDateTime createdAt;

}
