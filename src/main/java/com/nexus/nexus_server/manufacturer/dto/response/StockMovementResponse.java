package com.nexus.nexus_server.manufacturer.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public record StockMovementResponse(
        UUID movementId,
        UUID productId,
        String productCode,
        String productName,
        String movementType,
        Integer quantity,
        String referenceType,
        UUID referenceId,
        UUID performedBy,
        String note,
        OffsetDateTime createdAt
) {
}
