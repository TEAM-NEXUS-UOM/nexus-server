package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.manufacturer.dto.request.StockAdjustmentRequest;
import com.nexus.nexus_server.manufacturer.dto.request.StockImportRequest;
import com.nexus.nexus_server.manufacturer.dto.request.StockInRequest;
import com.nexus.nexus_server.manufacturer.dto.request.UpdateMinimumStockRequest;
import com.nexus.nexus_server.manufacturer.dto.response.ManufacturerStockResponse;
import com.nexus.nexus_server.manufacturer.dto.response.StockImportResponse;
import com.nexus.nexus_server.manufacturer.dto.response.StockMovementResponse;
import com.nexus.nexus_server.manufacturer.dto.response.StockSummaryResponse;
import com.nexus.nexus_server.manufacturer.service.ManufacturerStockService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer/stock")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
public class ManufacturerStockController {

    private final ManufacturerStockService manufacturerStockService;

    public ManufacturerStockController(
            ManufacturerStockService manufacturerStockService
    ) {
        this.manufacturerStockService = manufacturerStockService;
    }

    // Retrieve all active products with stock details.
    @GetMapping
    public List<ManufacturerStockResponse> getAllStock() {
        return manufacturerStockService.getAllStock();
    }

    // Retrieve stock details for one product.
    @GetMapping("/{productId}")
    public ManufacturerStockResponse getStockByProductId(
            @PathVariable UUID productId
    ) {
        return manufacturerStockService.getStockByProductId(productId);
    }

    // Retrieve overall manufacturer stock summary.
    @GetMapping("/summary")
    public StockSummaryResponse getStockSummary() {
        return manufacturerStockService.getStockSummary();
    }

    // Receive new stock.
    @PostMapping("/in")
    public ManufacturerStockResponse receiveStock(
            @Valid @RequestBody StockInRequest request,
            @AuthenticationPrincipal(expression = "userId") UUID userId
    ) {
        return manufacturerStockService.receiveStock(request, userId);
    }

    // Adjust the current quantity on hand.
    @PostMapping("/adjustments")
    public ManufacturerStockResponse adjustStock(
            @Valid @RequestBody StockAdjustmentRequest request,
            @AuthenticationPrincipal(expression = "userId") UUID userId
    ) {
        return manufacturerStockService.adjustStock(request, userId);
    }

    // Update the minimum stock level.
    @PatchMapping("/{productId}/minimum-stock")
    public ManufacturerStockResponse updateMinimumStock(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateMinimumStockRequest request
    ) {
        return manufacturerStockService.updateMinimumStock(
                productId,
                request
        );
    }

    // Retrieve all stock movements.
    @GetMapping("/movements")
    public List<StockMovementResponse> getAllMovements() {
        return manufacturerStockService.getAllMovements();
    }

    // Retrieve movements for one product.
    @GetMapping("/{productId}/movements")
    public List<StockMovementResponse> getMovementsByProductId(
            @PathVariable UUID productId
    ) {
        return manufacturerStockService.getMovementsByProductId(productId);
    }

    // Import multiple stock rows in one transaction.
    @PostMapping("/import")
    public StockImportResponse importStock(
            @Valid @RequestBody StockImportRequest request,
            @AuthenticationPrincipal(expression = "userId") UUID userId
    ) {
        return manufacturerStockService.importStock(request, userId);
    }
}