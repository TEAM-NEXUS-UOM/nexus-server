package com.nexus.nexus_server.auth.exception;

public class LoginAttemptException extends RuntimeException {

    public LoginAttemptException(String message) {
        super(message);
    }
}