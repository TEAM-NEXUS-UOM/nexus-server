package com.nexus.nexus_server.warehouse.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.UUID;

/** How many units of one allocation item were loaded onto the lorry. */
public record PickupItemRequest(

        @NotNull(message = "allocationItemId is required")
        UUID allocationItemId,

        @NotNull(message = "loadedQty is required")
        @PositiveOrZero(message = "loadedQty cannot be negative")
        Integer loadedQty
) {
}
