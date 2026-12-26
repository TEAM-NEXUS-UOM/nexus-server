package com.nexus.nexus_server.agent.repository;

import com.nexus.nexus_server.agent.entity.RetailOutlet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface RetailOutletRepository extends JpaRepository<RetailOutlet, UUID> {
    List<RetailOutlet> findByAreaId(UUID areaId);

    // All shops of several areas (an agency's areas), by name
    List<RetailOutlet> findByAreaIdInOrderByOutletNameAsc(Collection<UUID> areaIds);
}
