package com.nexus.nexus_server.warehouse.repository;

import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WarehouseAdminRepository extends JpaRepository<WarehouseAdmin, UUID> {
}
