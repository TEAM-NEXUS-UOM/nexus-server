package com.nexus.nexus_server.trip.dto;

import com.nexus.nexus_server.trip.enums.TripStopStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record TripStopDetailResponse(
        UUID tripStopId,
        UUID tripId,
        UUID outletId,
        String outletCode,
        String outletName,
        String ownerName,
        String contactNumber,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        Integer stopSequence,
        OffsetDateTime plannedArrivalAt,
        OffsetDateTime actualArrivalAt,
        OffsetDateTime completedAt,
        TripStopStatus status,
        String failureReason,
        List<TripItemResponse> items
) {
}
