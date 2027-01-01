package com.nexus.nexus_server.manufacturer.dto.response;

import java.util.UUID;

public record ConfirmSapReportResponse(
        UUID reportId,
        int confirmedOrders,
        String status,
        String message
) {
}