package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.*;
import com.nexus.nexus_server.warehouse.service.WarehouseAllocationQueryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/allocations")
@PreAuthorize("hasAnyRole('WAREHOUSE_ADMIN','WAREHOUSE_SUPERVISOR')")
public class WarehouseAllocationController {
    private final WarehouseAllocationQueryService service;
    public WarehouseAllocationController(WarehouseAllocationQueryService service) { this.service = service; }

    @GetMapping
    public List<WarehouseAllocationDetailResponse> list(@AuthenticationPrincipal CustomUserDetails user) { return service.list(user); }

    @GetMapping("/supervisors")
    public List<java.util.Map<String,String>> supervisors(@AuthenticationPrincipal CustomUserDetails user) { return service.supervisors(user); }

    @PatchMapping("/{id}/vehicle-verification")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    public WarehouseAllocationDetailResponse verifyVehicle(@PathVariable UUID id, @Valid @RequestBody WarehouseVehicleVerificationRequest request, @AuthenticationPrincipal CustomUserDetails user) { return service.verifyVehicle(id, request, user); }

    @PatchMapping("/{id}/schedule")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    public WarehouseAllocationDetailResponse schedule(@PathVariable UUID id, @Valid @RequestBody WarehouseScheduleUpdateRequest request, @AuthenticationPrincipal CustomUserDetails user) { return service.schedule(id, request, user); }

    @PatchMapping("/{id}/preparation")
    public WarehouseAllocationDetailResponse preparation(@PathVariable UUID id, @Valid @RequestBody WarehousePreparationRequest request, @AuthenticationPrincipal CustomUserDetails user) { return service.preparation(id, request, user); }

    @PatchMapping("/{id}/loaded-quantities")
    public WarehouseAllocationDetailResponse loaded(@PathVariable UUID id, @Valid @RequestBody WarehouseLoadedQuantitiesRequest request, @AuthenticationPrincipal CustomUserDetails user) { return service.loaded(id, request, user); }

    @PatchMapping("/{id}/review-queue")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    public WarehouseAllocationDetailResponse markForReview(@PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails user) { return service.markForReview(id, user); }

    @PatchMapping("/{id}/correction")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    public WarehouseAllocationDetailResponse correction(@PathVariable UUID id, @RequestBody java.util.Map<String,String> body, @AuthenticationPrincipal CustomUserDetails user) { return service.correction(id, body.get("reason"), user); }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    public WarehouseAllocationDetailResponse approve(@PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails user) { return service.approve(id, user); }

    @PatchMapping("/{id}/dispatch-review")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    public WarehouseAllocationDetailResponse dispatchReview(@PathVariable UUID id, @Valid @RequestBody WarehouseReviewRequest request, @AuthenticationPrincipal CustomUserDetails user) { return service.dispatchReview(id, request, user); }

    @PatchMapping("/{id}/supervisor-review")
    @PreAuthorize("hasRole('WAREHOUSE_SUPERVISOR')")
    public WarehouseAllocationDetailResponse supervisorReview(@PathVariable UUID id, @Valid @RequestBody WarehouseSupervisorReviewRequest request, @AuthenticationPrincipal CustomUserDetails user) { return service.supervisorReview(id, request, user); }
}
