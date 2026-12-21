package com.nexus.nexus_server.shipment.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.dto.CreateShipmentTripRequest;
import com.nexus.nexus_server.shipment.dto.MarkShipmentArrivedRequest;
import com.nexus.nexus_server.shipment.dto.ShipmentArrivalResponse;
import com.nexus.nexus_server.shipment.dto.ShipmentTripResponse;
import com.nexus.nexus_server.shipment.service.ShipmentTripService;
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
@RequestMapping("/api/shipment-trips")
@Tag(name = "Shipment trips", description = "Agency lorries collecting goods from the warehouse")
public class ShipmentTripController {

    private final ShipmentTripService shipmentTripService;

    public ShipmentTripController(
            ShipmentTripService shipmentTripService
    ) {

        this.shipmentTripService = shipmentTripService;

    }

    @GetMapping
    @PreAuthorize("hasRole('AGENCY_MANAGER')")
    @Operation(operationId = "listShipmentTrips", summary = "The agency's lorry trips, newest first")
    public List<ShipmentTripResponse> listShipmentTrips(@AuthenticationPrincipal CustomUserDetails user) {
        return shipmentTripService.listShipmentTrips(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AGENCY_MANAGER')")
    @Operation(operationId = "createShipmentTrip", summary = "Send an agency lorry to collect an allocation")
    public ShipmentTripResponse createShipmentTrip(
            @Valid @RequestBody CreateShipmentTripRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {

        return shipmentTripService.createShipmentTrip(request, user);
    }

    @PatchMapping("/{shipmentTripId}/arrived")
    @PreAuthorize("hasRole('AGENCY_MANAGER')")
    @Operation(operationId = "markShipmentArrived", summary = "Lorry reached the agency: receive the goods into stock")
    public ShipmentArrivalResponse markShipmentArrived(
            @PathVariable UUID shipmentTripId,
            @Valid @RequestBody(required = false) MarkShipmentArrivedRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return shipmentTripService.markArrived(shipmentTripId, request, user);
    }
}
