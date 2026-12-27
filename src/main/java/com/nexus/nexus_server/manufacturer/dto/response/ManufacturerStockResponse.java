package com.nexus.nexus_server.manufacturer.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ManufacturerStockResponse(
        UUID inventoryId,
        UUID productId,
        String productCode,
        String productName,
        String unitOfMeasure,
        Integer quantityOnHand,
        Integer quantityReserved,
        Integer quantityAvailable,
        Integer minimumStockLevel,
        boolean lowStock,
        OffsetDateTime updatedAt
) {
}
