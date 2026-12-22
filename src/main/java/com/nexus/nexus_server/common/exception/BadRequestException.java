package com.nexus.nexus_server.common.exception;

/**
 * Thrown when the client sent a request that is invalid for business reasons.
 * Mapped to 400 Bad Request by {@link GlobalExceptionHandler}.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
