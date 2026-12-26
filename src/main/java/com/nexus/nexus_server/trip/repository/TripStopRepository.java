package com.nexus.nexus_server.trip.repository;

import com.nexus.nexus_server.trip.entity.TripStop;
import com.nexus.nexus_server.trip.enums.TripStopStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TripStopRepository extends JpaRepository<TripStop, UUID> {

    List<TripStop> findByTripIdOrderByStopSequenceAsc(UUID tripId);
    List<TripStop> findByTripIdIn(List<UUID> tripIds);
    List<TripStop> findByTripIdAndStatusOrderByStopSequenceAsc(UUID tripId, TripStopStatus status);
    List<TripStop> findByTripIdInAndStatusOrderByStopSequenceAsc(List<UUID> tripIds, TripStopStatus status);
}
