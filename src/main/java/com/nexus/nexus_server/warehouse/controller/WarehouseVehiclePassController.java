package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.WarehouseVehiclePassResponse;
import com.nexus.nexus_server.warehouse.service.WarehouseVehiclePassService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/vehicle-passes")
public class WarehouseVehiclePassController {

private final WarehouseVehiclePassService service;

public WarehouseVehiclePassController(WarehouseVehiclePassService service) {
    this.service = service;
}

@GetMapping
@PreAuthorize("hasAnyRole('WAREHOUSE_ADMIN','WAREHOUSE_SUPERVISOR')")
public List<WarehouseVehiclePassResponse> list(
        @AuthenticationPrincipal CustomUserDetails user) {
    return service.list(user);
}

@PatchMapping("/{passId}/issue")
@PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
public WarehouseVehiclePassResponse issue(
        @PathVariable UUID passId,
        @AuthenticationPrincipal CustomUserDetails user) {
    return service.issue(passId, user);
}

@PatchMapping("/{passId}/reject")
@PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
public WarehouseVehiclePassResponse reject(
        @PathVariable UUID passId,
        @RequestBody Map<String, String> body,
        @AuthenticationPrincipal CustomUserDetails user) {
    return service.reject(passId, body.get("reason"), user);
}
}