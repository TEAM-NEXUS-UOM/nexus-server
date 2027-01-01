
package com.nexus.nexus_server.agency.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AgencyResponse(
        UUID agencyId,
        String agencyCode,
        String agencyName,
        String email,
        String contactNumber,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        UUID createdBy,
        OffsetDateTime deactivatedAt,
        UUID deactivatedBy
) {}
