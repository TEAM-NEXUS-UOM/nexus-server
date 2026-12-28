package com.nexus.nexus_server.manufacturer.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UpdateAgencyOrderItemRequest(
        @NotNull(message = "Requested quantity is required.")
        @Positive(message = "Requested quantity must be greater than zero.")
        Integer requestedQty
) {
}