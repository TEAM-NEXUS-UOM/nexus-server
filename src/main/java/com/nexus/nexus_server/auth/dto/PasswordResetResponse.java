package com.nexus.nexus_server.auth.dto;

public record PasswordResetResponse(
        String message,
        String resetToken
) {

    // Constructor for responses that do not contain a reset token.
    public PasswordResetResponse(String message) {
        this(message, null);
    }
}
