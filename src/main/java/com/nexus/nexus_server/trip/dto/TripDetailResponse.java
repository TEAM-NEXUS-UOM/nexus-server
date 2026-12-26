package com.nexus.nexus_server.trip.dto;

import com.nexus.nexus_server.trip.enums.DeliveryTripStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record TripDetailResponse(
        UUID tripId,
        UUID agencyId,
        UUID agentId,
        UUID driverId,
        UUID vehicleId,
        UUID scheduledBy,
        LocalDate tripDate,
        DeliveryTripStatus status,
        OffsetDateTime startedAt,
        OffsetDateTime endedAt,
        TripDriverDto driver,
        TripVehicleDto vehicle,
        List<TripStopDetailResponse> stops
) {
}
