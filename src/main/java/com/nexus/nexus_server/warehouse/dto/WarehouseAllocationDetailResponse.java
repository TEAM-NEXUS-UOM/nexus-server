package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record WarehouseAllocationDetailResponse(
        UUID dispatchAllocationId,
        UUID orderId,
        UUID agencyId,
        String agencyName,
        OffsetDateTime pickupScheduledAt,
        String loadingBay,
        DispatchAllocationStatus status,
        BigDecimal deliveryFee,
        UUID assignedSupervisorId,
        String reviewStatus,
        String correctionReason,
        Boolean vehicleArrived,
        String parkingArea,
        List<String> preparationChecks,
        List<String> supervisorPickupChecks,
        String dispatchReviewStatus,
        String dispatchReviewReason,
        OffsetDateTime supervisorReviewedAt,
        OffsetDateTime vehicleVerifiedAt,
        List<String> vehicleVerificationChecks,
        List<String> dispatchReviewChecks,
        List<String> supervisorReviewChecks,
        String notes,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<Item> items
) {
    public record Item(UUID dispatchAllocationItemId, UUID orderItemId, String productName,
                       Integer allocatedQty, Integer loadedQty) {}
}
