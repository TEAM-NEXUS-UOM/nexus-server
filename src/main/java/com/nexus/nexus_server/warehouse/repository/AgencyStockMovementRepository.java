package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.AgencyStockMovement;
import java.util.UUID;

public interface AgencyStockMovementRepository extends JpaRepository<AgencyStockMovement, UUID> {
    java.util.List<AgencyStockMovement> findByAgencyIdAndProductIdOrderByCreatedAtDesc(UUID agencyId, UUID productId);
}
