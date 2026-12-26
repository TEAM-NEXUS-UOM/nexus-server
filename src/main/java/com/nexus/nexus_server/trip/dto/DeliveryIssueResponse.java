package com.nexus.nexus_server.trip.dto;

import com.nexus.nexus_server.trip.enums.DeliveryIssueStatus;
import com.nexus.nexus_server.trip.enums.DeliveryIssueType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DeliveryIssueResponse(
        UUID issueId,
        UUID tripId,
        UUID tripStopId,
        UUID reportedBy,
        DeliveryIssueType issueType,
        String description,
        DeliveryIssueStatus status,
        UUID reviewedBy,
        BigDecimal latitude,
        BigDecimal longitude,
        OffsetDateTime reportedAt,
        OffsetDateTime resolvedAt
) {
}
