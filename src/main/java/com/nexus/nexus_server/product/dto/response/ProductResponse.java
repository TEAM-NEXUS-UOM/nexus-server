package com.nexus.nexus_server.product.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ProductResponse(
        UUID productId,
        String productCode,
        String productName,
        String description,
        String unitOfMeasure,
        BigDecimal unitWeightKg,
        Boolean isActive,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
