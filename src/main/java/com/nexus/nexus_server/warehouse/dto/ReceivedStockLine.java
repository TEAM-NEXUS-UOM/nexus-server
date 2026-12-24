package com.nexus.nexus_server.warehouse.dto;

import java.util.UUID;

/**
 * One product line the agency received from an allocation.
 * Returned by DispatchAllocationService.markDelivered so the caller can add it to agency stock.
 */
public record ReceivedStockLine(
        UUID productId,
        int quantity
) {
}
