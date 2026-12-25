package com.nexus.nexus_server.manufacturer.dto.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** An agency order with its product lines, as shown on the manufacturer's "send to warehouse" page. */
public record AgencyOrderResponse(
        UUID orderId,
        UUID reportId,
        String reportFileName,
        UUID agencyId,
        String agencyName,
        String status,
        OffsetDateTime createdAt,
        List<AgencyOrderItemResponse> items
) {
}
