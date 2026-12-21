package com.nexus.nexus_server.shipment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.UUID;

/** How many units of one allocation item actually reached the agency. */
public record ReceivedItemRequest(

        @NotNull(message = "allocationItemId is required")
        UUID allocationItemId,

        @NotNull(message = "receivedQty is required")
        @PositiveOrZero(message = "receivedQty cannot be negative")
        Integer receivedQty
) {
}
