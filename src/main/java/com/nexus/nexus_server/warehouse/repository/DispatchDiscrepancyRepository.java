package com.nexus.nexus_server.warehouse.repository;

import com.nexus.nexus_server.warehouse.entity.DispatchDiscrepancy;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface DispatchDiscrepancyRepository
extends JpaRepository<DispatchDiscrepancy, UUID> {

List<DispatchDiscrepancy> findByShipmentTripIdOrderByReportedAtDesc(UUID shipmentTripId);
}