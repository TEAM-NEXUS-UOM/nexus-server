package com.nexus.nexus_server.agency.controller;

import com.nexus.nexus_server.agency.dto.AgentSummaryResponse;
import com.nexus.nexus_server.agency.dto.OutletSummaryResponse;
import com.nexus.nexus_server.agency.dto.StockItemResponse;
import com.nexus.nexus_server.agency.service.AgencyLookupService;
import com.nexus.nexus_server.security.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/agency")
@PreAuthorize("hasRole('AGENCY_MANAGER')")
@Tag(name = "Agency lookups", description = "Agents, outlets and stock for planning delivery trips")
public class AgencyLookupController {

    private final AgencyLookupService agencyLookupService;

    public AgencyLookupController(AgencyLookupService agencyLookupService) {
        this.agencyLookupService = agencyLookupService;
    }

    @GetMapping("/agents")
    @Operation(operationId = "listAgencyAgents", summary = "List the agency's agents; ?activeOnly=true hides inactive accounts")
    public List<AgentSummaryResponse> listAgents(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return agencyLookupService.listAgents(activeOnly, user);
    }

    @GetMapping("/outlets")
    @Operation(operationId = "listAgencyOutlets", summary = "List shops in the agency's areas; ?activeOnly=true hides closed shops")
    public List<OutletSummaryResponse> listOutlets(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return agencyLookupService.listOutlets(activeOnly, user);
    }

    @GetMapping("/stock")
    @Operation(operationId = "listAgencyStock", summary = "List the agency's stock; ?inStockOnly=true keeps products with available quantity")
    public List<StockItemResponse> listStock(
            @RequestParam(defaultValue = "false") boolean inStockOnly,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return agencyLookupService.listStock(inStockOnly, user);
    }
}
