package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.manufacturer.dto.request.UpdateAgencyOrderItemRequest;
import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderItemResponse;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderItemManagementService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer/agency-order-items")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
public class AgencyOrderItemController {

    private final AgencyOrderItemManagementService service;

    public AgencyOrderItemController(
            AgencyOrderItemManagementService service
    ) {
        this.service = service;
    }

    @PatchMapping("/{itemId}")
    public AgencyOrderItemResponse updateRequestedQuantity(
            @PathVariable UUID itemId,
            @Valid @RequestBody UpdateAgencyOrderItemRequest request
    ) {
        return service.updateRequestedQuantity(itemId, request);
    }
}