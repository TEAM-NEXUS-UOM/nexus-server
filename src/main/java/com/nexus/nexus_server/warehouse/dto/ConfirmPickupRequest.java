package com.nexus.nexus_server.warehouse.dto;

import jakarta.validation.Valid;

import java.util.List;

/**
 * Optional body of POST /api/warehouse/shipment-trips/{id}/pickup.
 * List only items loaded short; every other item counts as fully loaded.
 */
public record ConfirmPickupRequest(

        @Valid
        List<PickupItemRequest> items,

        String signatureUrl,

        String remarks
) {
}
