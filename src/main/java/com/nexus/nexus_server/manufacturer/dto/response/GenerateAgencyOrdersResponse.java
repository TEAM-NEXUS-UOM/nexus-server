package com.nexus.nexus_server.manufacturer.dto.response;

import java.util.UUID;

public record GenerateAgencyOrdersResponse(
        UUID reportId,
        int generatedOrders,
        int generatedItems,
        String status
) {
}