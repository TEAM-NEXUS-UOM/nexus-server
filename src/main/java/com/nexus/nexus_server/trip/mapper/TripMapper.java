package com.nexus.nexus_server.trip.mapper;

import com.nexus.nexus_server.trip.dto.TripItemResponse;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.dto.TripStopResponse;
import com.nexus.nexus_server.trip.entity.DeliveryTrip;
import com.nexus.nexus_server.trip.entity.OutletAllocationItem;
import com.nexus.nexus_server.trip.entity.TripStop;

import java.util.List;

/** Converts trip entities into API responses. */
public final class TripMapper {

    private TripMapper() {
        // Utility class: only static methods, no instances
    }

    public static TripResponse toResponse(DeliveryTrip trip, List<TripStopResponse> stops) {
        return new TripResponse(
                trip.getTripId(),
                trip.getAgencyId(),
                trip.getAgentId(),
                trip.getDriverId(),
                trip.getVehicleId(),
                trip.getScheduledBy(),
                trip.getTripDate(),
                trip.getStatus(),
                trip.getStartedAt(),
                trip.getEndedAt(),
                stops
        );
    }

    public static TripStopResponse toStopResponse(TripStop stop, List<TripItemResponse> items) {
        return new TripStopResponse(
                stop.getTripStopId(),
                stop.getTripId(),
                stop.getOutletId(),
                stop.getStopSequence(),
                stop.getPlannedArrivalAt(),
                stop.getActualArrivalAt(),
                stop.getCompletedAt(),
                stop.getStatus(),
                stop.getFailureReason(),
                items
        );
    }

    public static TripItemResponse toItemResponse(OutletAllocationItem item, String productName) {
        return new TripItemResponse(item.getProductId(), productName, item.getAllocatedQty(), item.getDeliveredQty());
    }
}
