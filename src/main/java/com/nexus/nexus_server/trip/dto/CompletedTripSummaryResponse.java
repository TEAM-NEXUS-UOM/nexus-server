package com.nexus.nexus_server.trip.dto;

import java.time.LocalDate;
import java.util.UUID;

public record CompletedTripSummaryResponse(
        UUID tripId,
        LocalDate tripDate
) {
}
