package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.manufacturer.dto.request.SapReportImportRequest;
import com.nexus.nexus_server.manufacturer.dto.response.ConfirmSapReportResponse;
import com.nexus.nexus_server.manufacturer.dto.response.GenerateAgencyOrdersResponse;
import com.nexus.nexus_server.manufacturer.dto.response.SapReportImportResponse;
import com.nexus.nexus_server.manufacturer.dto.response.SapReportResponse;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderConfirmationService;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderGenerationService;
import com.nexus.nexus_server.manufacturer.service.SapReportImportService;
import com.nexus.nexus_server.manufacturer.service.SapReportQueryService;
import com.nexus.nexus_server.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer/sap-reports")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
public class SapReportController {

    private final SapReportImportService sapReportImportService;
    private final AgencyOrderGenerationService agencyOrderGenerationService;
    private final SapReportQueryService sapReportQueryService;
    private final AgencyOrderConfirmationService agencyOrderConfirmationService;

    public SapReportController(
            SapReportImportService sapReportImportService,
            AgencyOrderGenerationService agencyOrderGenerationService,
            SapReportQueryService sapReportQueryService,
            AgencyOrderConfirmationService agencyOrderConfirmationService
    ) {
        this.sapReportImportService = sapReportImportService;
        this.agencyOrderGenerationService = agencyOrderGenerationService;
        this.sapReportQueryService = sapReportQueryService;
        this.agencyOrderConfirmationService = agencyOrderConfirmationService;
    }

    @GetMapping
    public List<SapReportResponse> getAllReports() {
        return sapReportQueryService.getAllReports();
    }

    @PostMapping(
            value = "/import",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public SapReportImportResponse importReport(
            @Valid @ModelAttribute SapReportImportRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return sapReportImportService.importReport(request, user);
    }

    @PostMapping("/{reportId}/generate-orders")
    public GenerateAgencyOrdersResponse generateOrders(
            @PathVariable UUID reportId,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return agencyOrderGenerationService.generateOrders(reportId, user);
    }

    @PatchMapping("/{reportId}/confirm")
    public ConfirmSapReportResponse confirmEntireReport(
            @PathVariable UUID reportId
    ) {
        return agencyOrderConfirmationService.confirmEntireReport(reportId);
    }
}