package com.nexus.nexus_server.agency.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** A shop in one of the agency's areas, as shown in the trip planner's stop picker. */
public record OutletSummaryResponse(
        UUID outletId,
        String outletCode,
        String outletName,
        UUID areaId,
        String areaName,
        String address,
        String contactNumber,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean active
) {
}
