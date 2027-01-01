package com.nexus.nexus_server.manufacturer.dto.response;

import java.util.UUID;

public record AgencyOrderItemResponse(
        UUID orderItemId,
        UUID productId,
        String productName,
        Integer requestedQty,
        Integer manufacturerAllocatedQty,
        String manufacturerAllocationStatus
) {
}