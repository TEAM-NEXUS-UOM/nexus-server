package com.nexus.nexus_server.agency.controller;

import com.nexus.nexus_server.agency.dto.CreateVehicleRequest;
import com.nexus.nexus_server.agency.dto.UpdateVehicleRequest;
import com.nexus.nexus_server.agency.dto.VehicleResponse;
import com.nexus.nexus_server.agency.service.VehicleService;
import com.nexus.nexus_server.security.CustomUserDetails;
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
@RequestMapping("/api/agency/vehicles")
@PreAuthorize("hasRole('AGENCY_MANAGER')")
@Tag(name = "Agency vehicles", description = "The agency's vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping
    @Operation(operationId = "listVehicles", summary = "List the agency's vehicles")
    public List<VehicleResponse> listVehicles(@AuthenticationPrincipal CustomUserDetails user) {
        return vehicleService.listVehicles(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createVehicle", summary = "Add a vehicle (starts AVAILABLE)")
    public VehicleResponse createVehicle(
            @Valid @RequestBody CreateVehicleRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return vehicleService.createVehicle(request, user);
    }

    @PatchMapping("/{vehicleId}")
    @Operation(operationId = "updateVehicle", summary = "Edit a vehicle or change its status; active=false deactivates")
    public VehicleResponse updateVehicle(
            @PathVariable UUID vehicleId,
            @Valid @RequestBody UpdateVehicleRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return vehicleService.updateVehicle(vehicleId, request, user);
    }
}
