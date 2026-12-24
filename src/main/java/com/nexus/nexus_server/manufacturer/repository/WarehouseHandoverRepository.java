package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WarehouseHandoverRepository extends JpaRepository<WarehouseHandover, UUID> {

    // One handover per SAP report (uq_warehouse_handover_report)
    boolean existsBySapReport_ReportId(UUID reportId);

    List<WarehouseHandover> findByWarehouseIdOrderBySentAtDesc(UUID warehouseId);

    List<WarehouseHandover> findByWarehouseIdAndStatusOrderBySentAtDesc(UUID warehouseId, String status);
}
