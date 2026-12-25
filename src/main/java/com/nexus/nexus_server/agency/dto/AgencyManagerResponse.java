
package com.nexus.nexus_server.agency.dto;

import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AgencyManagerResponse(
        UUID userId,
        String fullName,
        String email,
        String contactNumber,
        String nic,
        Role role,
        AccountStatus accountStatus,
        UUID agencyId,
        String agencyName,
        OffsetDateTime lastLoginAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        OffsetDateTime deactivatedAt,
        boolean mustChangePassword
) {
    public static AgencyManagerResponse from(
            AppUser user,
            AgencyManager manager,
            Agency agency
    ) {
        return new AgencyManagerResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getContactNumber(),
                user.getNic(),
                user.getRole(),
                user.getAccountStatus(),
                manager.getAgencyId(),
                agency != null ? agency.getAgencyName() : null,
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getDeactivatedAt(),
                user.isMustChangePassword()
        );
    }
}
