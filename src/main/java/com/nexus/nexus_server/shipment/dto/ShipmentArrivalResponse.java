package com.nexus.nexus_server.shipment.dto;

import java.util.List;

/** Result of marking a lorry as arrived: the updated trip and the stock that was added. */
public record ShipmentArrivalResponse(
        ShipmentTripResponse trip,
        List<StockAddedResponse> stockAdded
) {
}
