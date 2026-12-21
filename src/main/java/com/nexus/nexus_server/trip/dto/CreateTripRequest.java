package com.nexus.nexus_server.trip.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Body of POST /api/trips: a delivery trip with its resources and shops. */
public record CreateTripRequest(

        @NotNull(message = "agentId is required")
        UUID agentId,

        @NotNull(message = "vehicleId is required")
        UUID vehicleId,

        // Optional: the database allows a trip without a driver
        UUID driverId,

        @NotNull(message = "tripDate is required")
        LocalDate tripDate,

        @NotEmpty(message = "a trip needs at least one stop")
        @Valid
        List<CreateTripStopRequest> stops
) {
}
