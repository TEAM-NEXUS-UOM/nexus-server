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
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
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
        String driverContactNumber,
        // Null for lorry trips made before agents were added
        String agentName,
        Boolean vehicleArrived,
        String parkingArea,
        List<String> preparationChecks,
        List<String> supervisorPickupChecks,
        java.time.OffsetDateTime supervisorReviewedAt,
        java.time.OffsetDateTime vehicleVerifiedAt,
        List<String> supervisorReviewChecks,
        String notes,
        List<WarehouseShipmentTripItemResponse> items
) {
}
