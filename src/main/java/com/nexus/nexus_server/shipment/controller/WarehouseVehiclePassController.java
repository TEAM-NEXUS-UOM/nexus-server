package com.nexus.nexus_server.shipment.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.dto.CancelVehiclePassRequest;
import com.nexus.nexus_server.shipment.dto.RejectVehiclePassRequest;
import com.nexus.nexus_server.shipment.dto.VehiclePassResponse;
import com.nexus.nexus_server.shipment.service.VehiclePassService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/vehicle-passes")
public class WarehouseVehiclePassController {
    private final VehiclePassService service;
    public WarehouseVehiclePassController(VehiclePassService service) { this.service = service; }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_ADMIN','WAREHOUSE_SUPERVISOR')")
    public List<VehiclePassResponse> list(@AuthenticationPrincipal CustomUserDetails user) { return service.listPasses(user); }

    @PatchMapping("/{id}/issue")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    public VehiclePassResponse issue(@PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails user) {
        return service.issue(id, user);
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    public VehiclePassResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectVehiclePassRequest request,
                                      @AuthenticationPrincipal CustomUserDetails user) {
        return service.reject(id, request.reason(), user);
    }

    @GetMapping("/scan/{token}")
    @PreAuthorize("hasRole('WAREHOUSE_SUPERVISOR')")
    public VehiclePassResponse scan(@PathVariable String token, @AuthenticationPrincipal CustomUserDetails user) { return service.scan(token, user); }

    @PatchMapping("/{id}/verify")
    @PreAuthorize("hasRole('WAREHOUSE_SUPERVISOR')")
    public VehiclePassResponse verify(@PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails user) {
        return service.verify(id, user);
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    public VehiclePassResponse cancel(@PathVariable UUID id, @Valid @RequestBody CancelVehiclePassRequest request,
                                      @AuthenticationPrincipal CustomUserDetails user) {
        return service.cancel(id, request.reason(), user);
    }
}
