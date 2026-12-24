package com.nexus.nexus_server.agency.dto;

import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Goods a warehouse has set aside for the agency, as the agency sees them. */
public record AgencyAllocationResponse(
        UUID dispatchAllocationId,
        UUID orderId,
        UUID warehouseId,
        LocalDate scheduledDate,
        OffsetDateTime pickupScheduledAt,
        String loadingBay,
        DispatchAllocationStatus status,
        String notes,
        // The agency lorry sent for it, or null if none yet
        UUID shipmentTripId,
        List<AllocationItemResponse> items
) {
}
