package com.nexus.nexus_server.auth.dto;

import com.nexus.nexus_server.auth.entity.AppUser;

import java.util.UUID;

public record CurrentUserResponse(
        UUID userId,
        String fullName,
        String email,
        String role,
        String accountStatus
) {

    public static CurrentUserResponse from(AppUser user) {
        return new CurrentUserResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.getAccountStatus().name()
        );
    }
}
