package com.nexus.nexus_server.trip.dto;

import com.nexus.nexus_server.trip.enums.TripStopStatus;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record UpdateTripStopStatusRequest(
        @NotNull(message = "Status is required")
        TripStopStatus status,
        String failureReason,
        OffsetDateTime actualArrivalAt,
        OffsetDateTime completedAt
) {
}
