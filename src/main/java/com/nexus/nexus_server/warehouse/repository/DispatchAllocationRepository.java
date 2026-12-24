package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import java.util.UUID;

public interface DispatchAllocationRepository extends JpaRepository<DispatchAllocation, UUID> {
    java.util.List<DispatchAllocation> findByScheduleId(UUID scheduleId);

    // Goods set aside for one agency, nearest pickup first
    java.util.List<DispatchAllocation> findByAgencyIdOrderByPickupScheduledAtDesc(UUID agencyId);

    java.util.List<DispatchAllocation> findByAgencyIdAndStatusOrderByPickupScheduledAtDesc(
            UUID agencyId, com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus status);

    // One allocation per order (uq_dispatch_allocation_order)
    boolean existsByOrderId(UUID orderId);
}
