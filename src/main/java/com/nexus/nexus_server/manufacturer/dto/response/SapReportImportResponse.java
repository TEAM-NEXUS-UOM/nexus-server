package com.nexus.nexus_server.manufacturer.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record SapReportImportResponse(
        UUID reportId,
        String fileName,
        LocalDate reportDate,
        String status,
        int importedItems,
        int agencyCount
) {
}