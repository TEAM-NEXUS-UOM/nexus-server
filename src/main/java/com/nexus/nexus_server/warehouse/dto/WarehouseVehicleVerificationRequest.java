package com.nexus.nexus_server.warehouse.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
public record WarehouseVehicleVerificationRequest(@NotBlank String registration, @NotBlank String driverName,
        @NotBlank String driverPhone, @NotEmpty List<String> checks) {}
