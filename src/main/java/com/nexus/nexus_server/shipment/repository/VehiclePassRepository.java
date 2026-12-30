package com.nexus.nexus_server.shipment.repository;

import com.nexus.nexus_server.shipment.entity.VehiclePass;
import com.nexus.nexus_server.shipment.enums.VehiclePassStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VehiclePassRepository extends JpaRepository<VehiclePass, UUID> {

Optional<VehiclePass> findByShipmentTripId(UUID shipmentTripId);

Optional<VehiclePass> findByQrToken(String qrToken);

List<VehiclePass> findAllByOrderByCreatedAtDesc();

boolean existsByShipmentTripId(UUID shipmentTripId);

List<VehiclePass> findByStatusOrderByValidOnAsc(VehiclePassStatus status);

List<VehiclePass> findByShipmentTripIdIn(List<UUID> shipmentTripIds);
}