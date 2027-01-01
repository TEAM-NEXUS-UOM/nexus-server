package com.nexus.nexus_server.manufacturer.dto.response;

public record StockImportResponse(
        int savedCount,
        long totalQuantity
) {
}