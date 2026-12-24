package com.nexus.nexus_server.shipment.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateShipmentTripRequest(

        @NotNull(message = "dispatchAllocationId is required")
        UUID dispatchAllocationId,

        @NotNull(message = "vehicleId is required")
        UUID vehicleId,

        @NotNull(message = "driverId is required")
        UUID driverId,

        @NotNull(message = "agentId is required")
        UUID agentId,

        // when the lorry is expected at the warehouse. Cannot be in the past

        @FutureOrPresent(message = "expectedPickupAt cannot be in the past")
        OffsetDateTime expectedPickupAt
) {


}
