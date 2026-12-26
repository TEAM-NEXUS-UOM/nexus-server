package com.nexus.nexus_server.warehouse.dto;

import java.util.UUID;

/** One product line to load onto an agency lorry. */
public record WarehouseShipmentTripItemResponse(
        UUID allocationItemId,
        UUID productId,
        String productName,
        Integer allocatedQty,
        Integer loadedQty
) {
}
