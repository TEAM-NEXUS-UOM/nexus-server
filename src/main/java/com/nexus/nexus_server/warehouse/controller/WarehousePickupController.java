package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.ConfirmPickupRequest;
import com.nexus.nexus_server.warehouse.dto.PickupConfirmationResponse;
import com.nexus.nexus_server.warehouse.service.PickupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/shipment-trips")
@Tag(name = "Warehouse pickups", description = "The warehouse confirms agency lorries have collected their goods")
public class WarehousePickupController {

    private final PickupService pickupService;

    public WarehousePickupController(PickupService pickupService) {
        this.pickupService = pickupService;
    }

    @PostMapping("/{shipmentTripId}/pickup")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('WAREHOUSE_SUPERVISOR')")
    @Operation(operationId = "confirmPickup", summary = "Supervisor confirms the agency lorry loaded and left")
    public PickupConfirmationResponse confirmPickup(
            @PathVariable UUID shipmentTripId,
            @Valid @RequestBody(required = false) ConfirmPickupRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return pickupService.confirmPickup(shipmentTripId, request, user);
    }
}
