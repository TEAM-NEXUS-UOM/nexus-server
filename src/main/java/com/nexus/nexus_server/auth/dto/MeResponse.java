package com.nexus.nexus_server.auth.dto;

import java.util.UUID;

public record MeResponse(
        UUID userId,
        String fullName,
        String email,
        String role
) {
}
