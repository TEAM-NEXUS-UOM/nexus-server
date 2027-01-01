
package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderItemAllocationResponse;
import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.dto.response.WarehouseSummaryResponse;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderAllocationService;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderConfirmationService;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderQueryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
@Tag(
        name = "Manufacturer lookups",
        description = "Orders, warehouses and stock allocation for the manufacturer workflow"
)
public class ManufacturerLookupController {

    private final AgencyOrderQueryService agencyOrderQueryService;
    private final AgencyOrderConfirmationService agencyOrderConfirmationService;
    private final AgencyOrderAllocationService agencyOrderAllocationService;

    public ManufacturerLookupController(
            AgencyOrderQueryService agencyOrderQueryService,
            AgencyOrderConfirmationService agencyOrderConfirmationService,
            AgencyOrderAllocationService agencyOrderAllocationService
    ) {
        this.agencyOrderQueryService = agencyOrderQueryService;
        this.agencyOrderConfirmationService = agencyOrderConfirmationService;
        this.agencyOrderAllocationService = agencyOrderAllocationService;
    }

    /**
     * List agency orders.
     */
    @GetMapping("/agency-orders")
    @Operation(
            operationId = "listAgencyOrders",
            summary = "List agency orders"
    )
    public List<AgencyOrderResponse> listOrders(
            @RequestParam(required = false) AgencyOrderStatus status
    ) {
        return agencyOrderQueryService.listOrders(status);
    }

    /**
     * List active warehouses available for handover.
     */
    @GetMapping("/warehouses")
    @Operation(
            operationId = "listWarehouses",
            summary = "List active warehouses available for handover"
    )
    public List<WarehouseSummaryResponse> listWarehouses() {
        return agencyOrderQueryService.listWarehouses();
    }

    /**
     * Confirm a draft agency order.
     */
    @PatchMapping("/agency-orders/{id}/confirm")
    @Operation(
            operationId = "confirmAgencyOrder",
            summary = "Confirm a draft agency order"
    )
    public AgencyOrderResponse confirmOrder(
            @PathVariable UUID id
    ) {
        return agencyOrderConfirmationService.confirmOrder(id);
    }

    /**
     * Reject an individual agency order item.
     */
    @PostMapping("/agency-order-items/{itemId}/reject")
    @Operation(
            operationId = "rejectAgencyOrderItem",
            summary = "Reject an individual agency order item"
    )
    public AgencyOrderItemAllocationResponse rejectOrderItem(
            @PathVariable UUID itemId,
            @AuthenticationPrincipal(expression = "userId") UUID userId
    ) {
        return agencyOrderAllocationService.reject(itemId, userId);
    }
}
