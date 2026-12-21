package com.nexus.nexus_server.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/** When and where the agencies may collect the goods of a received handover. */
public record ReceiveHandoverRequest(

        @NotNull(message = "scheduledDate is required")
        LocalDate scheduledDate,

        @NotNull(message = "pickupScheduledAt is required")
        OffsetDateTime pickupScheduledAt,

        @NotBlank(message = "loadingBay is required")
        @Size(max = 20, message = "loadingBay can have at most 20 characters")
        String loadingBay
) {
}
