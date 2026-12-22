package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.agency.enums.VehicleType;
import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** An agency lorry coming to this warehouse, with what it should take: the supervisor's pickup list. */
public record WarehouseShipmentTripResponse(
        UUID shipmentTripId,
        ShipmentTripStatus status,
        OffsetDateTime expectedPickupAt,
        UUID dispatchAllocationId,
        DispatchAllocationStatus allocationStatus,
        String loadingBay,
        UUID agencyId,
        String agencyName,
        String vehicleRegistrationNumber,
        VehicleType vehicleType,
        String driverName,
        String driverLicenceNumber,
        // Null for lorry trips made before agents were added
        String agentName,
        List<WarehouseShipmentTripItemResponse> items
) {
}
