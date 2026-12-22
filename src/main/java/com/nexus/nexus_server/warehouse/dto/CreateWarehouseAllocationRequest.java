package com.nexus.nexus_server.warehouse.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
public record CreateWarehouseAllocationRequest(
    @NotNull UUID scheduleId, @NotNull UUID orderId, @NotNull UUID agencyId,
    OffsetDateTime pickupScheduledAt, @Size(max=20) String loadingBay, String notes,
    @NotEmpty List<@Valid AllocationLine> items
) { public record AllocationLine(@NotNull UUID orderItemId, @NotNull @Positive Integer allocatedQty) {} }
