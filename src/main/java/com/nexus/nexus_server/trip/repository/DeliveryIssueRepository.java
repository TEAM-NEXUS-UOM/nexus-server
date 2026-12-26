package com.nexus.nexus_server.trip.repository;

import com.nexus.nexus_server.trip.entity.DeliveryIssue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DeliveryIssueRepository extends JpaRepository<DeliveryIssue, UUID> {

    List<DeliveryIssue> findByTripIdOrderByReportedAtDesc(UUID tripId);

    List<DeliveryIssue> findByTripIdAndTripStopIdIsNullOrderByReportedAtDesc(UUID tripId);
}
