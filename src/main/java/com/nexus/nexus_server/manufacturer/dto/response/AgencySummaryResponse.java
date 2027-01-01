package com.nexus.nexus_server.manufacturer.dto.response;

import java.util.UUID;

public record AgencySummaryResponse(
        UUID agencyId,
        String agencyCode,
        String agencyName
) {
}