package com.nexus.nexus_server.agency.controller;

import com.nexus.nexus_server.agency.dto.CreateDriverRequest;
import com.nexus.nexus_server.agency.dto.DriverResponse;
import com.nexus.nexus_server.agency.dto.UpdateDriverRequest;
import com.nexus.nexus_server.agency.service.DriverService;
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
@RequestMapping("/api/agency/drivers")
@PreAuthorize("hasRole('AGENCY_MANAGER')")
@Tag(name = "Agency drivers", description = "The agency's drivers (staff records, no login)")
public class DriverController {

    private final DriverService driverService;

    public DriverController(DriverService driverService) {
        this.driverService = driverService;
    }

    @GetMapping
    @Operation(operationId = "listDrivers", summary = "List the agency's drivers; filter with ?active=true|false")
    public List<DriverResponse> listDrivers(
            @RequestParam(required = false) Boolean active,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return driverService.listDrivers(active, user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createDriver", summary = "Add a driver")
    public DriverResponse createDriver(
            @Valid @RequestBody CreateDriverRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return driverService.createDriver(request, user);
    }

    @PatchMapping("/{driverId}")
    @Operation(operationId = "updateDriver", summary = "Edit a driver; send active=false to deactivate")
    public DriverResponse updateDriver(
            @PathVariable UUID driverId,
            @Valid @RequestBody UpdateDriverRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return driverService.updateDriver(driverId, request, user);
    }
}
