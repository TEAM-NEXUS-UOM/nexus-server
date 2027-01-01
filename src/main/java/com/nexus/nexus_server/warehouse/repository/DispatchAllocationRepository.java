package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import java.util.UUID;

public interface DispatchAllocationRepository extends JpaRepository<DispatchAllocation, UUID> {
    @org.springframework.data.jpa.repository.Query("select a from DispatchAllocation a where a.scheduleId in (select s.scheduleId from DispatchSchedule s where s.warehouseId = :warehouseId) order by a.updatedAt desc")
    java.util.List<DispatchAllocation> findAllForWarehouse(@org.springframework.data.repository.query.Param("warehouseId") UUID warehouseId);

    java.util.List<DispatchAllocation> findByScheduleId(UUID scheduleId);

    // Which of these orders already have an allocation (one allocation per order)
    @org.springframework.data.jpa.repository.Query("SELECT a.orderId FROM DispatchAllocation a WHERE a.orderId IN :orderIds")
    java.util.List<UUID> findOrderIdsWithAllocation(
            @org.springframework.data.repository.query.Param("orderIds") java.util.Collection<UUID> orderIds);

    // Goods set aside for one agency, nearest pickup first
    java.util.List<DispatchAllocation> findByAgencyIdOrderByPickupScheduledAtDesc(UUID agencyId);

    java.util.List<DispatchAllocation> findByAgencyIdAndStatusOrderByPickupScheduledAtDesc(
            UUID agencyId, com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus status);

    // One allocation per order (uq_dispatch_allocation_order)
    boolean existsByOrderId(UUID orderId);
    boolean existsByScheduleIdAndDispatchAllocationIdNot(UUID scheduleId, UUID dispatchAllocationId);
}
