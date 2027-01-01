package com.nexus.nexus_server.shipment.dto;

import jakarta.validation.constraints.NotBlank;

public record CancelVehiclePassRequest(@NotBlank String reason) {}
