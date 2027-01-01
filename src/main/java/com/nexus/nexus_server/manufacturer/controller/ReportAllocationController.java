package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.manufacturer.dto.response.ReportAllocationPreviewResponse;
import com.nexus.nexus_server.manufacturer.service.ReportAllocationService;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer/sap-reports")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
public class ReportAllocationController {

    private final ReportAllocationService allocationService;

    public ReportAllocationController(
            ReportAllocationService allocationService
    ) {
        this.allocationService = allocationService;
    }

    @PostMapping("/{reportId}/allocation/preview")
    public ReportAllocationPreviewResponse preview(
            @PathVariable UUID reportId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return allocationService.preview(
                reportId,
                userDetails.getUserId()
        );
    }

    @PostMapping("/{reportId}/allocation/confirm")
    public ReportAllocationPreviewResponse confirm(
            @PathVariable UUID reportId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return allocationService.confirm(
                reportId,
                userDetails.getUserId()
        );
    }
}