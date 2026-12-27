
package com.nexus.nexus_server.manufacturer.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record SapReportItemResponse(
        UUID reportItemId,
        UUID agencyId,
        String agencyName,
        UUID productId,
        String productName,
        Integer quantity,
        BigDecimal duePayment
) {
}
