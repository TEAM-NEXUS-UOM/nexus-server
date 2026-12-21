package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.AgencyInventory;
import java.util.UUID;

public interface AgencyInventoryRepository extends JpaRepository<AgencyInventory, UUID> {
    java.util.List<AgencyInventory> findByAgencyId(UUID agencyId);

    // One stock row per agency and product (uq_agency_inventory_product)
    java.util.Optional<AgencyInventory> findByAgencyIdAndProductId(UUID agencyId, UUID productId);
}

