package com.plankit.backend.exception;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException(String loginId) {
        super(loginId);
    }
}
