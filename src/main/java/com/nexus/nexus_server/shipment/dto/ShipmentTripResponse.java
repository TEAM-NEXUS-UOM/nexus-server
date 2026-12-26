package com.nexus.nexus_server.shipment.dto;

import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ShipmentTripResponse(

        UUID shipmentTripId,
        UUID dispatchAllocationId,
        UUID vehicleId,
        UUID driverId,
        UUID agentId,
        UUID scheduledBy,
        ShipmentTripStatus status,
        OffsetDateTime expectedPickupAt,
        OffsetDateTime pickedUpAt,
        OffsetDateTime arrivedAt

) {

}
