package com.nexus.nexus_server.warehouse.mapper;

import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.warehouse.dto.WarehouseShipmentTripItemResponse;
import com.nexus.nexus_server.warehouse.dto.WarehouseShipmentTripResponse;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;

import java.util.List;

/** Builds the supervisor's pickup-list response from a trip and the records around it. */
public final class WarehouseTripMapper {

    private WarehouseTripMapper() {
        // Utility class: only static methods, no instances
    }

    public static WarehouseShipmentTripResponse toResponse(
            ShipmentTrip trip,
            DispatchAllocation allocation,
            String agencyName,
            Vehicle vehicle,
            Driver driver,
            String agentName,
            List<WarehouseShipmentTripItemResponse> items
    ) {
        return new WarehouseShipmentTripResponse(
                trip.getShipmentTripId(),
                trip.getStatus(),
                trip.getCreatedAt(),
                trip.getUpdatedAt(),
                // The trip may carry no time of its own; the warehouse planned the slot on the allocation
                trip.getExpectedPickupAt() != null ? trip.getExpectedPickupAt() : allocation.getPickupScheduledAt(),
                allocation.getDispatchAllocationId(),
                allocation.getStatus(),
                allocation.getLoadingBay(),
                allocation.getAgencyId(),
                agencyName,
                vehicle.getRegistrationNumber(),
                vehicle.getVehicleType(),
                driver.getFullName(),
                driver.getLicenceNumber(),
                driver.getContactNumber(),
                agentName,
                allocation.getVehicleArrived(),
                allocation.getParkingArea(),
                allocation.getPreparationChecks() == null || allocation.getPreparationChecks().isBlank()
                        ? List.of() : java.util.Arrays.asList(allocation.getPreparationChecks().split("\\n")),
                allocation.getSupervisorPickupChecks() == null || allocation.getSupervisorPickupChecks().isBlank()
                        ? List.of() : java.util.Arrays.asList(allocation.getSupervisorPickupChecks().split("\\n")),
                allocation.getSupervisorReviewedAt(),
                allocation.getVehicleVerifiedAt(),
                allocation.getSupervisorReviewChecks() == null || allocation.getSupervisorReviewChecks().isBlank()
                        ? List.of() : java.util.Arrays.asList(allocation.getSupervisorReviewChecks().split("\\n")),
                allocation.getNotes(),
                items
        );
    }
}
