package com.nexus.nexus_server.manufacturer.dto.response;

import java.util.UUID;

/** One order line handed to the warehouse. */
public record HandoverItemResponse(
        UUID handoverItemId,
        UUID orderItemId,
        UUID orderId,
        UUID agencyId,
        String agencyName,
        UUID productId,
        String productName,
        Integer quantity
) {
}
