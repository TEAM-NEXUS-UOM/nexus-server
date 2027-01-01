package com.nexus.nexus_server.shipment.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.dto.CancelVehiclePassRequest;
import com.nexus.nexus_server.shipment.service.VehiclePassService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/vehicle-passes")
public class ShipmentVehiclePassController {

private final VehiclePassService service;

public ShipmentVehiclePassController(VehiclePassService service) {
    this.service = service;
}

@GetMapping("/scan/{token}")
@PreAuthorize("hasRole('WAREHOUSE_SUPERVISOR')")
public Object scan(
        @PathVariable String token,
        @AuthenticationPrincipal CustomUserDetails user) {
    return service.scan(token, user);
}

@PatchMapping("/{id}/verify")
@PreAuthorize("hasRole('WAREHOUSE_SUPERVISOR')")
public Object verify(
        @PathVariable UUID id,
        @AuthenticationPrincipal CustomUserDetails user) {
    return service.verify(id, user);
}

@PatchMapping("/{id}/cancel")
@PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
public Object cancel(
        @PathVariable UUID id,
        @Valid @RequestBody CancelVehiclePassRequest request,
        @AuthenticationPrincipal CustomUserDetails user) {
    return service.cancel(id, request.reason(), user);
}
}