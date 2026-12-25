
package com.nexus.nexus_server.auth.dto;

import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AdminUserResponse(
        UUID userId,
        String fullName,
        String email,
        String contactNumber,
        String nic,
        Role role,
        AccountStatus accountStatus,
        OffsetDateTime lastLoginAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        OffsetDateTime deactivatedAt
) {
    public static AdminUserResponse from(AppUser user) {
        return new AdminUserResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getContactNumber(),
                user.getNic(),
                user.getRole(),
                user.getAccountStatus(),
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getDeactivatedAt()
        );
    }
}
