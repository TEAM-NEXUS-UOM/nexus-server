package com.nexus.nexus_server.manufacturer.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/** Body of POST /api/warehouse-handovers: which confirmed orders go to which warehouse. */
public record CreateHandoverRequest(

        @NotNull(message = "warehouseId is required")
        UUID warehouseId,

        @NotEmpty(message = "orderIds must have at least one order")
        List<@NotNull(message = "orderIds cannot contain null") UUID> orderIds
) {
}
