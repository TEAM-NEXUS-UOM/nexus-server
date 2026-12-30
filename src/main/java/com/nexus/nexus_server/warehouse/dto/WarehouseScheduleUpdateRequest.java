package com.nexus.nexus_server.warehouse.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record WarehouseScheduleUpdateRequest(
        @NotNull OffsetDateTime pickupScheduledAt,
        @NotNull UUID supervisorId,
        @NotNull String loadingBay,
        @NotNull @DecimalMin("0.00") BigDecimal deliveryFee,
        String reason
) {}
