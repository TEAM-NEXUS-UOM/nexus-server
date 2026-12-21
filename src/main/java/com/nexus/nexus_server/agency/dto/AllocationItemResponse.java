package com.nexus.nexus_server.agency.dto;

import java.util.UUID;

/** One product line of an allocation, with what was loaded and received so far. */
public record AllocationItemResponse(
        UUID allocationItemId,
        UUID productId,
        String productName,
        Integer allocatedQty,
        Integer loadedQty,
        Integer receivedQty
) {
}
