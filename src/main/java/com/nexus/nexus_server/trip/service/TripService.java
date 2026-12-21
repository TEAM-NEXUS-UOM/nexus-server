package com.nexus.nexus_server.trip.service;


import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.dto.TripStopResponse;
import com.nexus.nexus_server.trip.entity.DeliveryTrip;
import com.nexus.nexus_server.trip.entity.TripStop;
import com.nexus.nexus_server.trip.enums.DeliveryTripStatus;
import com.nexus.nexus_server.trip.repository.DeliveryTripRepository;
import com.nexus.nexus_server.trip.repository.TripStopRepository;
import org.springframework.stereotype.Service;

import org.springframework.security.access.AccessDeniedException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;


@Service
public class TripService {

    private final DeliveryTripRepository deliveryTripRepository;
    private final TripStopRepository tripStopRepository;
    private final AgencyManagerRepository agencyManagerRepository;

    public TripService(

            DeliveryTripRepository deliveryTripRepository,
            TripStopRepository tripStopRepository,
            AgencyManagerRepository agencyManagerRepository

    ) {
        this.deliveryTripRepository = deliveryTripRepository;
        this.tripStopRepository = tripStopRepository;
        this.agencyManagerRepository = agencyManagerRepository;
    }

    public List<TripResponse> getTodayTrips(CustomUserDetails userDetails) {

        UUID userId = userDetails.getUserId();
        Role role = userDetails.getUser().getRole();

        LocalDate today = AppTime.today();

        List<DeliveryTrip> trips;

        if (role == Role.AGENT) {

            trips = deliveryTripRepository.findByAgentIdAndTripDate(
                    userId,
                    today
            );

        } else if (role == Role.AGENCY_MANAGER) {

            AgencyManager agencyManager = agencyManagerRepository.findById(userId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Agency manager not found")
                    );

            UUID agencyId = agencyManager.getAgencyId();

            trips = deliveryTripRepository.findByAgencyIdAndTripDateAndStatusIn(
                    agencyId,
                    today,
                    Arrays.asList(DeliveryTripStatus.values())
            );
        }else {

            throw new AccessDeniedException(
                    "You are not authorized to access trips"
            );
        }

        List<UUID> tripIds = trips.stream()
                .map(DeliveryTrip::getTripId)
                .toList();

        List<TripStop> stops = tripIds.isEmpty()
        ? List.of()
        : tripStopRepository.findByTripIdIn(tripIds);

        Map<UUID, List<TripStopResponse>> stopsByTrip = stops.stream()
                .collect(Collectors.groupingBy(
                        TripStop::getTripId,
                        Collectors.mapping(
                                stop -> new TripStopResponse(
                                        stop.getTripStopId(),
                                        stop.getTripId(),
                                        stop.getOutletId(),
                                        stop.getStopSequence(),
                                        stop.getPlannedArrivalAt(),
                                        stop.getActualArrivalAt(),
                                        stop.getCompletedAt(),
                                        stop.getStatus(),
                                        stop.getFailureReason()
                                ),
                                Collectors.toList()
                        )
                ));
        return trips.stream()
                .map(
                        trip -> new TripResponse(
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
                                stopsByTrip.getOrDefault(trip.getTripId(), List.of())
                        ))
                .toList();
    }
}
