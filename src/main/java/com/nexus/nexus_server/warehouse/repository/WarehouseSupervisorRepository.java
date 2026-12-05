package com.nexus.nexus_server.warehouse.repository;

import com.nexus.nexus_server.warehouse.entity.WarehouseSupervisor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WarehouseSupervisorRepository extends JpaRepository<WarehouseSupervisor, UUID> {
}
