package com.nexus.nexus_server.agency.dto;

import com.nexus.nexus_server.agency.enums.VehicleStatus;
import com.nexus.nexus_server.agency.enums.VehicleType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

/**
 * Body of PATCH /api/agency/vehicles/{id}. Every field is optional:
 * only the fields that are sent are changed. Registration number cannot be changed.
 */
public record UpdateVehicleRequest(

        VehicleType vehicleType,

        @DecimalMin(value = "0.01", message = "maxLoadKg must be greater than 0")
        @Digits(integer = 8, fraction = 2, message = "maxLoadKg can have at most 2 decimal places")
        BigDecimal maxLoadKg,

        // AVAILABLE, UNDER_MAINTENANCE or OUT_OF_SERVICE. ON_TRIP is set only by trips.
        VehicleStatus operationalStatus,

        // false = deactivate the vehicle (kept for history, not deleted)
        Boolean active
) {
}
