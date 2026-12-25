package com.nexus.nexus_server.manufacturer.dto.response;

public record StockSummaryResponse(
        long totalProducts,
        long totalQuantityOnHand,
        long totalQuantityReserved,
        long totalQuantityAvailable,
        long lowStockProducts,
        long outOfStockProducts
) {
}
