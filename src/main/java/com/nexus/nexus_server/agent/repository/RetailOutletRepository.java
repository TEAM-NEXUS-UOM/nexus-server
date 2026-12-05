package com.nexus.nexus_server.agent.repository;

import com.nexus.nexus_server.agent.entity.RetailOutlet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RetailOutletRepository extends JpaRepository<RetailOutlet, UUID> {
    List<RetailOutlet> findByAreaId(UUID areaId);
}