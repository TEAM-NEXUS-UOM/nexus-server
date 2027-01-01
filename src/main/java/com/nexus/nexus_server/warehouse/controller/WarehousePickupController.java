package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.shipment.entity.VehiclePass;
import com.nexus.nexus_server.shipment.service.VehiclePassService;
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
import org.springframework.security.access.AccessDeniedException;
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
    private final VehiclePassService vehiclePassService;
    @org.springframework.beans.factory.annotation.Autowired
    private com.nexus.nexus_server.warehouse.service.WarehouseVehiclePassService warehouseVehiclePassService;

    public WarehousePickupController(
            PickupService pickupService,
            WarehouseTripService warehouseTripService,
            VehiclePassService vehiclePassService
    ) {
        this.pickupService = pickupService;
        this.warehouseTripService = warehouseTripService;
        this.vehiclePassService = vehiclePassService;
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


    @PatchMapping("/{shipmentTripId}/vehicle-pass/verify")
    @PreAuthorize("hasRole('WAREHOUSE_SUPERVISOR')")
    @Operation(operationId = "verifyWarehouseVehiclePass", summary = "Supervisor checks the issued vehicle pass before pickup")
    public com.nexus.nexus_server.warehouse.dto.WarehouseVehiclePassResponse verifyVehiclePass(
            @PathVariable UUID shipmentTripId,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        boolean assignedToSupervisor = warehouseTripService.listTrips(null, user).stream()
                .anyMatch(trip -> trip.shipmentTripId().equals(shipmentTripId));
        if (!assignedToSupervisor) {
            throw new AccessDeniedException("This lorry is not assigned to the signed-in warehouse supervisor");
        }
        vehiclePassService.verifyPass(shipmentTripId, user.getUserId());
        return warehouseVehiclePassService.byTrip(shipmentTripId);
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
        boolean assignedToSupervisor = warehouseTripService.listTrips(null, user).stream()
                .anyMatch(trip -> trip.shipmentTripId().equals(shipmentTripId));
        if (!assignedToSupervisor) {
            throw new AccessDeniedException("This lorry is not assigned to the signed-in warehouse supervisor");
        }
        return pickupService.confirmPickup(shipmentTripId, request, user);
    }
}
