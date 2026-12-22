package com.nexus.nexus_server.warehouse.controller;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.CreateWarehouseAllocationRequest;
import com.nexus.nexus_server.warehouse.dto.PickupConfirmationRequest;
import com.nexus.nexus_server.warehouse.service.WarehouseFlowService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
public class WarehouseFlowController {
 private final WarehouseFlowService service;
 public WarehouseFlowController(WarehouseFlowService service){this.service=service;}
 @GetMapping("/api/warehouse/handovers") @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
 public List<Map<String,Object>> handovers(@AuthenticationPrincipal CustomUserDetails user){return service.getHandovers(user);}
 @PatchMapping("/api/warehouse/handovers/{handoverId}/receive") @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
 public Map<String,Object> receive(@PathVariable UUID handoverId,@AuthenticationPrincipal CustomUserDetails user){return service.receiveHandover(handoverId,user);}
 @PostMapping("/api/warehouse/allocations") @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
 public Map<String,Object> allocate(@Valid @RequestBody CreateWarehouseAllocationRequest request,@AuthenticationPrincipal CustomUserDetails user){return service.createAllocation(request,user);}
 @GetMapping("/api/agency/allocations") @PreAuthorize("hasRole('AGENCY_MANAGER')")
 public List<Map<String,Object>> agencyAllocations(@AuthenticationPrincipal CustomUserDetails user){return service.getAgencyAllocations(user);}
 @PostMapping("/api/shipment-trips/{id}/pickup") @PreAuthorize("hasRole('WAREHOUSE_SUPERVISOR')")
 public Map<String,Object> pickup(@PathVariable UUID id,@Valid @RequestBody PickupConfirmationRequest request,@AuthenticationPrincipal CustomUserDetails user){return service.confirmPickup(id,request,user);}
}
