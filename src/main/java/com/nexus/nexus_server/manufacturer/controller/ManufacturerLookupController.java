package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.dto.response.AgencySummaryResponse;
import com.nexus.nexus_server.manufacturer.dto.WarehouseSummaryResponse;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/manufacturer")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
@Tag(name = "Manufacturer lookups", description = "Orders, agencies and warehouses for manufacturer pages")
public class ManufacturerLookupController {

    private final AgencyOrderQueryService agencyOrderQueryService;
    private final AgencyRepository agencyRepository;

    public ManufacturerLookupController(
            AgencyOrderQueryService agencyOrderQueryService,
            AgencyRepository agencyRepository
    ) {
        this.agencyOrderQueryService = agencyOrderQueryService;
        this.agencyRepository = agencyRepository;
    }

    @GetMapping("/agency-orders")
    @Operation(operationId = "listAgencyOrders",
            summary = "List agency orders; ?status=CONFIRMED shows the orders that can still be sent to a warehouse")
    public List<AgencyOrderResponse> listOrders(@RequestParam(required = false) AgencyOrderStatus status) {
        return agencyOrderQueryService.listOrders(status);
    }

    @GetMapping("/warehouses")
    @Operation(operationId = "listWarehouses", summary = "List the active warehouses a handover can be sent to")
    public List<WarehouseSummaryResponse> listWarehouses() {
        return agencyOrderQueryService.listWarehouses();
    }

    
}