package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;

import java.util.UUID;

/** Result of the warehouse confirming that the agency lorry took the goods. */
public record PickupConfirmationResponse(
        UUID pickupConfirmationId,
        UUID shipmentTripId,
        UUID confirmedBy,
        ShipmentTripStatus shipmentTripStatus,
        DispatchAllocationStatus allocationStatus,
        String orderStatus
) {
}
