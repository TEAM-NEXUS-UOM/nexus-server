package com.nexus.nexus_server.manufacturer.dto.response;

import java.util.UUID;

public record AgencyOrderItemAllocationResponse(
        UUID orderItemId,
        UUID productId,
        String productName,
        Integer requestedQty,
        Integer quantityOnHand,
        Integer quantityReserved,
        Integer quantityAvailable,
        Integer shortageQty,
        Integer allocatedQty,
        String allocationStatus,
        String message
) {
}