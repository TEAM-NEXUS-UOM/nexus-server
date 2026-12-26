package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.warehouse.dto.ConfirmPickupRequest;
import com.nexus.nexus_server.warehouse.dto.PickupConfirmationResponse;
import com.nexus.nexus_server.warehouse.dto.WarehouseShipmentTripResponse;
import com.nexus.nexus_server.warehouse.service.PickupService;
import com.nexus.nexus_server.warehouse.service.WarehouseTripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/shipment-trips")
@Tag(name = "Warehouse pickups", description = "The warehouse confirms agency lorries have collected their goods")
public class WarehousePickupController {

    private final PickupService pickupService;
    private final WarehouseTripService warehouseTripService;

    public WarehousePickupController(PickupService pickupService, WarehouseTripService warehouseTripService) {
        this.pickupService = pickupService;
        this.warehouseTripService = warehouseTripService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_ADMIN','WAREHOUSE_SUPERVISOR')")
    @Operation(operationId = "listWarehouseShipmentTrips",
            summary = "Agency lorries coming to this warehouse; ?status=SCHEDULED shows those still to be picked up")
    public List<WarehouseShipmentTripResponse> listTrips(
            @RequestParam(required = false) ShipmentTripStatus status,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return warehouseTripService.listTrips(status, user);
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
