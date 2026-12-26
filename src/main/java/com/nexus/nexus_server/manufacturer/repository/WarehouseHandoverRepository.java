package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface WarehouseHandoverRepository extends JpaRepository<WarehouseHandover, UUID> {

    // One handover per SAP report (uq_warehouse_handover_report)
    boolean existsBySapReport_ReportId(UUID reportId);

    // Which of these SAP reports already have a handover (one query, not one per report)
    @Query("SELECT h.sapReport.reportId FROM WarehouseHandover h WHERE h.sapReport.reportId IN :reportIds")
    List<UUID> findReportIdsAlreadyHandedOver(@Param("reportIds") Collection<UUID> reportIds);

    List<WarehouseHandover> findByWarehouseIdOrderBySentAtDesc(UUID warehouseId);

    List<WarehouseHandover> findByWarehouseIdAndStatusOrderBySentAtDesc(UUID warehouseId, String status);
}
