package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.warehouse.enums.WarehouseReportType;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record WarehouseReportResponse(
    UUID reportId, UUID warehouseId, UUID generatedBy, WarehouseReportType reportType,
    String title, LocalDate periodStart, LocalDate periodEnd, String fileUrl,
    OffsetDateTime generatedAt
) {}
