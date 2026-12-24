package com.nexus.nexus_server.trip.dto;

import java.util.UUID;

/** A product planned for a stop, and how much has been delivered so far. */
public record TripItemResponse(
        UUID productId,
        Integer allocatedQty,
        Integer deliveredQty
) {
}
