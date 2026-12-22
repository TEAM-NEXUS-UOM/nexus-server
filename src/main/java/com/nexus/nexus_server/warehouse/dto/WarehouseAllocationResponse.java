package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** An allocation the warehouse just created. */
public record WarehouseAllocationResponse(
        UUID dispatchAllocationId,
        UUID scheduleId,
        UUID orderId,
        UUID agencyId,
        OffsetDateTime pickupScheduledAt,
        String loadingBay,
        DispatchAllocationStatus status,
        String notes,
        List<Item> items
) {
    public record Item(UUID allocationItemId, UUID orderItemId, Integer allocatedQty) {
    }
}
