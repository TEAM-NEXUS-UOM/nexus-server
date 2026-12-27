
package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.dto.WarehouseSummaryResponse;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderConfirmationService;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
@Tag(
        name = "Manufacturer lookups",
        description = "Orders and warehouses for the manufacturer's order management workflow"
)
public class ManufacturerLookupController {

    private final AgencyOrderQueryService agencyOrderQueryService;
    private final AgencyOrderConfirmationService agencyOrderConfirmationService;

    public ManufacturerLookupController(
            AgencyOrderQueryService agencyOrderQueryService,
            AgencyOrderConfirmationService agencyOrderConfirmationService
    ) {
        this.agencyOrderQueryService = agencyOrderQueryService;
        this.agencyOrderConfirmationService = agencyOrderConfirmationService;
    }

    @GetMapping("/agency-orders")
    @Operation(
            operationId = "listAgencyOrders",
            summary = "List agency orders; ?status=CONFIRMED shows orders that can still be sent to a warehouse"
    )
    public List<AgencyOrderResponse> listOrders(
            @RequestParam(required = false) AgencyOrderStatus status
    ) {
        return agencyOrderQueryService.listOrders(status);
    }

    @GetMapping("/warehouses")
    @Operation(
            operationId = "listWarehouses",
            summary = "List active warehouses available for handover"
    )
    public List<WarehouseSummaryResponse> listWarehouses() {
        return agencyOrderQueryService.listWarehouses();
    }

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
}
