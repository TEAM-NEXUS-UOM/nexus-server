package com.nexus.nexus_server.agency.dto;

import com.nexus.nexus_server.agency.enums.VehicleStatus;
import com.nexus.nexus_server.agency.enums.VehicleType;

import java.math.BigDecimal;
import java.util.UUID;

public record VehicleResponse(
        UUID vehicleId,
        UUID agencyId,
        String registrationNumber,
        VehicleType vehicleType,
        BigDecimal maxLoadKg,
        VehicleStatus operationalStatus,
        boolean active
) {
}
