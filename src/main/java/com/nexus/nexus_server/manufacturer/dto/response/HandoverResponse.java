package com.nexus.nexus_server.manufacturer.dto.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** A handover of goods from the manufacturer to a warehouse. */
public record HandoverResponse(
        UUID handoverId,
        String handoverReference,
        UUID reportId,
        UUID warehouseId,
        String status,
        OffsetDateTime sentAt,
        OffsetDateTime receivedAt,
        List<HandoverItemResponse> items
) {
}
