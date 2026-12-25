package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.manufacturer.dto.request.CreateHandoverRequest;
import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;
import com.nexus.nexus_server.manufacturer.service.HandoverService;
import com.nexus.nexus_server.security.CustomUserDetails;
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
@RequestMapping("/api/warehouse-handovers")
@Tag(name = "Warehouse handovers", description = "The manufacturer sends confirmed orders to a warehouse")
public class WarehouseHandoverController {

    private final HandoverService handoverService;

    public WarehouseHandoverController(HandoverService handoverService) {
        this.handoverService = handoverService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
    @Operation(operationId = "createHandover", summary = "Send confirmed orders to a warehouse")
    public HandoverResponse createHandover(
            @Valid @RequestBody CreateHandoverRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return handoverService.createHandover(request, user);
    }
}
