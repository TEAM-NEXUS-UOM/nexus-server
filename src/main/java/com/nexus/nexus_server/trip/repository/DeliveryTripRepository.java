package com.nexus.nexus_server.trip.repository;

import com.nexus.nexus_server.trip.entity.DeliveryTrip;
import com.nexus.nexus_server.trip.enums.DeliveryTripStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DeliveryTripRepository extends JpaRepository<DeliveryTrip, UUID> {

    List<DeliveryTrip> findByAgencyIdOrderByTripDateDesc(UUID agencyId);

    List<DeliveryTrip> findByAgentIdOrderByTripDateDesc(UUID agentId);

    List<DeliveryTrip> findByAgencyIdAndTripDateAndStatusIn(
            UUID agencyId,
            LocalDate tripDate,
            List<DeliveryTripStatus>
                    statuses
    );

    List<DeliveryTrip> findByAgentIdAndTripDate(
            UUID agentId,
            LocalDate tripDate
    );

    List<DeliveryTrip> findByAgentIdAndStatusOrderByTripDateDesc(
            UUID agentId,
            DeliveryTripStatus status
    );

    List<DeliveryTrip> findByAgencyIdAndStatusOrderByTripDateDesc(
            UUID agencyId,
            DeliveryTripStatus status
    );

}
