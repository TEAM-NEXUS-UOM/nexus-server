package com.nexus.nexus_server.agency.mapper;

import com.nexus.nexus_server.agency.dto.DriverResponse;
import com.nexus.nexus_server.agency.dto.VehicleResponse;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;

/** Converts driver and vehicle entities into API responses. */
public final class FleetMapper {

    private FleetMapper() {
        // Utility class: only static methods, no instances
    }

    public static DriverResponse toResponse(Driver driver) {
        return new DriverResponse(
                driver.getDriverId(),
                driver.getAgencyId(),
                driver.getFullName(),
                driver.getNic(),
                driver.getContactNumber(),
                driver.getAddress(),
                driver.getLicenceNumber(),
                driver.getLicenceExpiryDate(),
                driver.isActive()
        );
    }

    public static VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getVehicleId(),
                vehicle.getAgencyId(),
                vehicle.getRegistrationNumber(),
                vehicle.getVehicleType(),
                vehicle.getMaxLoadKg(),
                vehicle.getOperationalStatus(),
                vehicle.isActive()
        );
    }
}
