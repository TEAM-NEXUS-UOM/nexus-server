package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.CreateWarehouseAllocationRequest;
import com.nexus.nexus_server.warehouse.dto.WarehouseAllocationResponse;
import com.nexus.nexus_server.warehouse.service.WarehouseFlowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/warehouse/allocations")
@Tag(name = "Warehouse allocations", description = "The warehouse sets goods aside for an agency")
public class WarehouseFlowController {

    private final WarehouseFlowService warehouseFlowService;

    public WarehouseFlowController(WarehouseFlowService warehouseFlowService) {
        this.warehouseFlowService = warehouseFlowService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    @Operation(operationId = "createWarehouseAllocation", summary = "Set goods of one order aside for its agency")
    public WarehouseAllocationResponse createAllocation(
            @Valid @RequestBody CreateWarehouseAllocationRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return warehouseFlowService.createAllocation(request, user);
    }
}
