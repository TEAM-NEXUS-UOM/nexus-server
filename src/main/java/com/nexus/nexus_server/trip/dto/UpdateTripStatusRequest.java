package com.nexus.nexus_server.trip.dto;

import com.nexus.nexus_server.trip.enums.DeliveryTripStatus;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record UpdateTripStatusRequest(
        @NotNull(message = "Status is required")
        DeliveryTripStatus status,
        OffsetDateTime startedAt,
        OffsetDateTime endedAt
) {
}
