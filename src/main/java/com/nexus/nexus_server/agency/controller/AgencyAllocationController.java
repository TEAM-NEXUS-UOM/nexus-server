package com.nexus.nexus_server.agency.controller;

import com.nexus.nexus_server.agency.dto.AgencyAllocationResponse;
import com.nexus.nexus_server.agency.dto.AllocationReviewResponse;
import com.nexus.nexus_server.agency.dto.ReviewAllocationRequest;
import com.nexus.nexus_server.agency.service.AgencyAllocationService;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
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
@RequestMapping("/api/agency/allocations")
@PreAuthorize("hasRole('AGENCY_MANAGER')")
@Tag(name = "Agency allocations", description = "Goods the warehouse set aside for the agency")
public class AgencyAllocationController {

    private final AgencyAllocationService agencyAllocationService;

    public AgencyAllocationController(AgencyAllocationService agencyAllocationService) {
        this.agencyAllocationService = agencyAllocationService;
    }

    @GetMapping
    @Operation(operationId = "listAgencyAllocations",
            summary = "Goods set aside for my agency; ?status=PENDING shows the ones waiting for a decision")
    public List<AgencyAllocationResponse> listAllocations(
            @RequestParam(required = false) DispatchAllocationStatus status,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return agencyAllocationService.listAllocations(status, user);
    }

    @PostMapping("/{dispatchAllocationId}/review")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "reviewAllocation", summary = "Accept, reject or ask for changes to an allocation")
    public AllocationReviewResponse reviewAllocation(
            @PathVariable UUID dispatchAllocationId,
            @Valid @RequestBody ReviewAllocationRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return agencyAllocationService.reviewAllocation(dispatchAllocationId, request, user);
    }
}
