package com.nexus.nexus_server.manufacturer.dto.response;

import java.util.List;
import java.util.UUID;

public record ReportAllocationPreviewResponse(
        UUID reportId,
        boolean alreadyConfirmed,
        List<ProductAllocationPreview> products,
        List<ItemAllocationPreview> items
) {

    public record ProductAllocationPreview(
            UUID productId,
            Integer totalRequested,
            Integer availableStock,
            Integer proposedAllocatedQty,
            Integer unallocatedQty,
            Double allocationPercentage
    ) {
    }

    public record ItemAllocationPreview(
            UUID orderId,
            UUID orderItemId,
            UUID productId,
            Integer requestedQty,
            Integer proposedAllocatedQty,
            Integer unallocatedQty,
            String allocationStatus
    ) {
    }
}