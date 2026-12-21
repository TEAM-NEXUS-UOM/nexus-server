package com.nexus.nexus_server.shipment.repository;

import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ShipmentTripRepository extends JpaRepository <ShipmentTrip, UUID> {

    // Derived query: Spring builds "SELECT count(*) > 0 ... WHERE dispatch_allocation_id = ?"
    // from the method name. The name uses the Java field (dispatchAllocationId), not the column.
    boolean existsByDispatchAllocationId(UUID dispatchAllocationId);

}
