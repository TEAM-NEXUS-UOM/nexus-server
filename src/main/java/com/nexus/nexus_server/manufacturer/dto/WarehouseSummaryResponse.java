package com.nexus.nexus_server.manufacturer.dto;

import java.util.UUID;

/** A warehouse a handover can be sent to. */
public record WarehouseSummaryResponse(
        UUID warehouseId,
        String warehouseCode,
        String warehouseName,
        String address
) {
}
