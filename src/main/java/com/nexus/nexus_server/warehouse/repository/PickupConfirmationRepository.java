package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.PickupConfirmation;
import java.util.UUID;

public interface PickupConfirmationRepository extends JpaRepository<PickupConfirmation, UUID> {
    java.util.List<PickupConfirmation> findByShipmentTripId(UUID shipmentTripId);
}
