package com.nexus.nexus_server.warehouse.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Goods of one agency order to set aside, on a schedule of the admin's warehouse. */
public record CreateWarehouseAllocationRequest(
        @NotNull(message = "scheduleId is required")
        UUID scheduleId,

        @NotNull(message = "orderId is required")
        UUID orderId,

        @NotNull(message = "agencyId is required")
        UUID agencyId,

        OffsetDateTime pickupScheduledAt,

        @Size(max = 20, message = "loadingBay can have at most 20 characters")
        String loadingBay,

        String notes,

        @NotEmpty(message = "items must have at least one line")
        List<@NotNull @Valid AllocationLine> items
) {
    public record AllocationLine(
            @NotNull(message = "orderItemId is required")
            UUID orderItemId,

            @NotNull(message = "allocatedQty is required")
            @Positive(message = "allocatedQty must be more than 0")
            Integer allocatedQty
    ) {
    }
}
