
package com.nexus.nexus_server.manufacturer.dto.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record SapReportResponse(
        UUID reportId,
        String fileName,
        LocalDate reportDate,
        String status,
        OffsetDateTime uploadedAt,
        OffsetDateTime updatedAt,
        List<SapReportItemResponse> items
) {
}
