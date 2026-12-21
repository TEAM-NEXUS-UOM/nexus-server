package com.nexus.nexus_server.agency.dto;

import com.nexus.nexus_server.agency.enums.VehicleType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Body of POST /api/agency/vehicles. New vehicles start AVAILABLE. */
public record CreateVehicleRequest(

        @NotBlank(message = "registrationNumber is required")
        @Size(max = 20, message = "registrationNumber can be at most 20 characters")
        String registrationNumber,

        @NotNull(message = "vehicleType is required")
        VehicleType vehicleType,

        // NUMERIC(10,2) in the database: up to 8 digits before the point, 2 after
        @NotNull(message = "maxLoadKg is required")
        @DecimalMin(value = "0.01", message = "maxLoadKg must be greater than 0")
        @Digits(integer = 8, fraction = 2, message = "maxLoadKg can have at most 2 decimal places")
        BigDecimal maxLoadKg
) {
}
