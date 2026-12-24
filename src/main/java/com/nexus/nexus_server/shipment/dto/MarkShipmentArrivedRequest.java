package com.nexus.nexus_server.shipment.dto;

import jakarta.validation.Valid;

import java.util.List;

/**
 * Optional body of PATCH /api/shipment-trips/{id}/arrived.
 * Only list the items that arrived short; every other item counts as fully received.
 */
public record MarkShipmentArrivedRequest(

        @Valid
        List<ReceivedItemRequest> items
) {
}
