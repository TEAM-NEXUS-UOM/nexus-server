package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.WarehouseReport;
import java.util.UUID;

public interface WarehouseReportRepository extends JpaRepository<WarehouseReport, UUID> {
    java.util.List<WarehouseReport> findByWarehouseIdOrderByGeneratedAtDesc(UUID warehouseId);
}
