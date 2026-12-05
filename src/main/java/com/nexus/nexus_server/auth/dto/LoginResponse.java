
package com.nexus.nexus_server.auth.dto;

import java.util.UUID;

public class LoginResponse {

    private String message;
    private String accessToken;
    private String tokenType;
    private UUID userId;
    private String fullName;
    private String email;
    private String role;

    public LoginResponse() {
    }

    public LoginResponse(
            String message,
            String accessToken,
            String tokenType,
            UUID userId,
            String fullName,
            String email,
            String role
    ) {
        this.message = message;
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    public String getMessage() {
        return message;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }
}
