package com.jiralite.backend.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String loginId) {
        super("User not found: loginId=" + loginId);
    }
}
