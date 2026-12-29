package com.nexus.nexus_server.agency.dto;

import java.util.UUID;
import java.math.BigDecimal;

/**
 * One product in the agency's stock. availableQuantity (on hand − reserved) is what a
 * delivery trip may still take, the same figure POST /api/trips checks against.
 */
public record StockItemResponse(
        UUID productId,
        String productCode,
        String productName,
        String unitOfMeasure,
        BigDecimal unitWeightKg,
        int quantityOnHand,
        int quantityReserved,
        int availableQuantity,
        Integer reorderLevel
) {
}
