package com.nexus.nexus_server.trip.dto;

import com.nexus.nexus_server.trip.enums.TripStopStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record TripStopResponse(

        UUID tripStopId,
        UUID tripId,
        UUID outletId,
        Integer stopSequence,
        OffsetDateTime plannedArrivalAt,
        OffsetDateTime actualArrivalAt,
        OffsetDateTime completedAt,
        TripStopStatus status,
        String failureReason,
        List<TripItemResponse> items

) {
}
