package com.nexus.nexus_server.shipment.dto;

import java.util.UUID;

/** Stock added to the agency for one product when a lorry arrives. */
public record StockAddedResponse(
        UUID productId,
        int quantityReceived,
        int quantityOnHand
) {
}
