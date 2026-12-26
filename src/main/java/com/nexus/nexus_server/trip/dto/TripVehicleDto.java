package com.nexus.nexus_server.trip.dto;

import com.nexus.nexus_server.agency.enums.VehicleStatus;
import com.nexus.nexus_server.agency.enums.VehicleType;

import java.math.BigDecimal;
import java.util.UUID;

public record TripVehicleDto(
        UUID vehicleId,
        String registrationNumber,
        VehicleType vehicleType,
        BigDecimal maxLoadKg,
        VehicleStatus operationalStatus
) {
}
