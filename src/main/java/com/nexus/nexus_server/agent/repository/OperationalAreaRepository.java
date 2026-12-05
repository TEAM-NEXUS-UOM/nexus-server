package com.nexus.nexus_server.agent.repository;

import com.nexus.nexus_server.agent.entity.OperationalArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OperationalAreaRepository extends JpaRepository<OperationalArea, UUID> {
    List<OperationalArea> findByAgencyId(UUID agencyId);
}