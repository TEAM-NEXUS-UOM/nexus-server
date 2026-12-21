package com.nexus.nexus_server.trip.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** One shop on the trip, in the order the agent visits it. */
public record CreateTripStopRequest(

        @NotNull(message = "outletId is required")
        UUID outletId,

        // Visit order set by the manager: 1, 2, 3 ... (no route optimisation yet)
        @NotNull(message = "stopSequence is required")
        @Positive(message = "stopSequence must be 1 or more")
        Integer stopSequence,

        // Optional
        OffsetDateTime plannedArrivalAt,

        @NotEmpty(message = "each stop needs at least one item")
        @Valid
        List<TripItemRequest> items
) {
}
