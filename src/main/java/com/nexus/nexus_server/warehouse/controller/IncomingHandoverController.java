package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;
import com.nexus.nexus_server.manufacturer.enums.HandoverStatus;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.HandoverReceivedResponse;
import com.nexus.nexus_server.warehouse.dto.ReceiveHandoverRequest;
import com.nexus.nexus_server.warehouse.service.HandoverReceiptService;
import com.nexus.nexus_server.warehouse.service.IncomingHandoverService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/handovers")
@PreAuthorize("hasAnyRole('WAREHOUSE_ADMIN','WAREHOUSE_SUPERVISOR')")
@Tag(name = "Warehouse incoming handovers", description = "Goods the manufacturer has sent to this warehouse")
public class IncomingHandoverController {

    private final IncomingHandoverService incomingHandoverService;
    private final HandoverReceiptService handoverReceiptService;

    public IncomingHandoverController(
            IncomingHandoverService incomingHandoverService,
            HandoverReceiptService handoverReceiptService
    ) {
        this.incomingHandoverService = incomingHandoverService;
        this.handoverReceiptService = handoverReceiptService;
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

    @PatchMapping("/{handoverId}/receive")
    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    @Operation(operationId = "receiveHandover",
            summary = "Receive a handover and plan the pickups: one schedule, one PENDING allocation per agency order")
    public HandoverReceivedResponse receiveHandover(
            @PathVariable UUID handoverId,
            @Valid @RequestBody ReceiveHandoverRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return handoverReceiptService.receiveHandover(handoverId, request, user);
    }
}
