package com.nexus.nexus_server.shipment.mapper;

import com.nexus.nexus_server.shipment.dto.ShipmentTripResponse;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;

/** Converts ShipmentTrip entities into API responses. */

public class ShipmentTripMapper {

    private ShipmentTripMapper() {
        // Utility class: only static methods, no instances
    }
        public static ShipmentTripResponse toResponse(ShipmentTrip trip) {
            return new ShipmentTripResponse(
                    trip.getShipmentTripId(),
                    trip.getDispatchAllocationId(),
                    trip.getVehicleId(),
                    trip.getDriverId(),
                    trip.getAgentId(),
                    trip.getScheduledBy(),
                    trip.getStatus(),
                    trip.getExpectedPickupAt(),
                    trip.getPickedUpAt(),
                    trip.getArrivedAt()
            );
    }
}
