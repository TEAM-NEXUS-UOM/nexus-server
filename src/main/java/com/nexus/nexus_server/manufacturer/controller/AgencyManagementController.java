
package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.agency.dto.AgencyResponse;
import com.nexus.nexus_server.agency.dto.CreateAgencyRequest;
import com.nexus.nexus_server.agency.dto.UpdateAgencyRequest;
import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.manufacturer.dto.response.AgencySummaryResponse;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;
import com.nexus.nexus_server.manufacturer.service.AgencyManagementService;
import com.nexus.nexus_server.security.CustomUserDetails;

import io.swagger.v3.oas.annotations.Operation;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer/agencies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
public class AgencyManagementController {

    private final AgencyManagementService agencyManagementService;
    private final AgencyRepository agencyRepository;

    @GetMapping
    @Operation(summary = "Get all agencies")
    public List<AgencyResponse> getAllAgencies() {
        return agencyManagementService.getAllAgencies();
    }

    // Active agencies only for employee assignment dropdowns.
    @GetMapping("/active")
    @Operation(summary = "Get active agencies")
    public List<AgencySummaryResponse> getActiveAgencies() {
        return agencyRepository.findByActiveTrue()
                .stream()
                .sorted(Comparator.comparing(
                        Agency::getAgencyName,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .map(agency -> new AgencySummaryResponse(
                        agency.getAgencyId(),
                        agency.getAgencyCode(),
                        agency.getAgencyName()
                ))
                .toList();
    }

    @GetMapping("/{agencyId}")
    @Operation(summary = "Get agency by ID")
    public AgencyResponse getAgencyById(
            @PathVariable UUID agencyId
    ) {
        return agencyManagementService.getAgencyById(agencyId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create agency")
    public AgencyResponse createAgency(
            @RequestBody CreateAgencyRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return agencyManagementService.createAgency(
                request,
                currentUser.getUserId()
        );
    }

    @PutMapping("/{agencyId}")
    @Operation(summary = "Update agency")
    public AgencyResponse updateAgency(
            @PathVariable UUID agencyId,
            @RequestBody UpdateAgencyRequest request
    ) {
        return agencyManagementService.updateAgency(agencyId, request);
    }

    @PatchMapping("/{agencyId}/deactivate")
    @Operation(summary = "Deactivate agency")
    public AgencyResponse deactivateAgency(
            @PathVariable UUID agencyId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return agencyManagementService.deactivateAgency(
                agencyId,
                currentUser.getUserId()
        );
    }

    @PatchMapping("/{agencyId}/reactivate")
    @Operation(summary = "Reactivate agency")
    public AgencyResponse reactivateAgency(
            @PathVariable UUID agencyId
    ) {
        return agencyManagementService.reactivateAgency(agencyId);
    }
}
