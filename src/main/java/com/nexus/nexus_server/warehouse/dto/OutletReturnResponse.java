package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.warehouse.enums.OutletReturnStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record OutletReturnResponse(
    UUID returnId, UUID outletId, UUID recordedBy, UUID collectedStopId,
    String reason, OutletReturnStatus status, OffsetDateTime createdAt,
    OffsetDateTime collectedAt, List<OutletReturnItemResponse> items
) {}
