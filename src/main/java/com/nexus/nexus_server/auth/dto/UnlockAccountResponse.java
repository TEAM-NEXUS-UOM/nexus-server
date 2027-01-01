
package com.nexus.nexus_server.auth.dto;

import java.util.UUID;

public record UnlockAccountResponse(
        String message,
        UUID userId,
        String email,
        String accountStatus,
        int failedLoginAttempts
) {
}
