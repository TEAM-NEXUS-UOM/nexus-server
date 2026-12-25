package com.nexus.nexus_server.manufacturer.dto.response;

import java.util.UUID;

/** One product line of an agency order. */
public record AgencyOrderItemResponse(
        UUID orderItemId,
        UUID productId,
        String productName,
        Integer requestedQty
) {
}
