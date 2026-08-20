package com.jiralite.backend.exception;

public class LoginIdAlreadyExistsException extends RuntimeException {
    public LoginIdAlreadyExistsException(String loginId) {
        super("already exists loginId: " + loginId);
    }
}
