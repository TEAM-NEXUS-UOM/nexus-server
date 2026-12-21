package com.nexus.nexus_server.shipment.repository;

import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ShipmentTripRepository extends JpaRepository<ShipmentTrip, UUID> {

    // Derived query: Spring builds "SELECT count(*) > 0 ... WHERE dispatch_allocation_id = ?"
    // from the method name. The name uses the Java field (dispatchAllocationId), not the column.
    boolean existsByDispatchAllocationId(UUID dispatchAllocationId);

    List<ShipmentTrip> findByDispatchAllocationIdIn(Collection<UUID> dispatchAllocationIds);

    // shipment_trip has no agency_id: the agency comes from its dispatch allocation (JPQL subquery)
    @Query("""
            SELECT t FROM ShipmentTrip t
            WHERE t.dispatchAllocationId IN (
                SELECT a.dispatchAllocationId FROM DispatchAllocation a WHERE a.agencyId = :agencyId
            )
            ORDER BY t.createdAt DESC
            """)
    List<ShipmentTrip> findAllOfAgency(@Param("agencyId") UUID agencyId);
}
