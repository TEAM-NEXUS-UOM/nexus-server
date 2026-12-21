package com.nexus.nexus_server.common.exception;

/**
 * Thrown when a request conflicts with the current state of a resource
 * (for example, checking in twice on the same day).
 * Mapped to 409 Conflict by {@link GlobalExceptionHandler}.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
