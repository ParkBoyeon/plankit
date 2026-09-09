package com.jiralite.backend.exception;

public class InvalidRefreshTokenException extends RuntimeException {
    public InvalidRefreshTokenException(String reason) { super(reason); }
}
