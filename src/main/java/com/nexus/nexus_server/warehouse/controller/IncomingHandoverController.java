package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.manufacturer.dto.HandoverResponse;
import com.nexus.nexus_server.manufacturer.enums.HandoverStatus;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.service.IncomingHandoverService;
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
@RequestMapping("/api/warehouse/handovers")
@PreAuthorize("hasAnyRole('WAREHOUSE_ADMIN','WAREHOUSE_SUPERVISOR')")
@Tag(name = "Warehouse incoming handovers", description = "Goods the manufacturer has sent to this warehouse")
public class IncomingHandoverController {

    private final IncomingHandoverService incomingHandoverService;

    public IncomingHandoverController(IncomingHandoverService incomingHandoverService) {
        this.incomingHandoverService = incomingHandoverService;
    }

    @GetMapping
    @Operation(operationId = "listIncomingHandovers",
            summary = "Handovers sent to my warehouse; ?status=SENT shows the ones waiting")
    public List<HandoverResponse> listHandovers(
            @RequestParam(required = false) HandoverStatus status,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return incomingHandoverService.listHandovers(status, user);
    }
}
