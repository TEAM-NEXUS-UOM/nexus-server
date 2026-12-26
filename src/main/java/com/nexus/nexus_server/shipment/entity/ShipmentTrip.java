package com.nexus.nexus_server.shipment.entity;

import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * An agency lorry sent to collect one dispatch allocation from the warehouse.
 * Table: shipment_trip.
 */
@Entity
@Table(name = "shipment_trip")
@Getter
@Setter
public class ShipmentTrip {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "shipment_trip_id", nullable = false)
    private UUID shipmentTripId;

    // One lorry trip per allocation (uq_shipment_trip_allocation)
    @Column(name = "dispatch_allocation_id", nullable = false, unique = true)
    private UUID dispatchAllocationId;

    @Column(name = "vehicle_id", nullable = false)
    private UUID vehicleId;

    @Column(name = "driver_id", nullable = false)
    private UUID driverId;

    // The agent who goes with the lorry; empty only on trips made before agents were added
    @Column(name = "agent_id")
    private UUID agentId;

    // The agency manager who sent the lorry
    @Column(name = "scheduled_by", nullable = false)
    private UUID scheduledBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ShipmentTripStatus status = ShipmentTripStatus.SCHEDULED;

    @Column(name = "expected_pickup_at")
    private OffsetDateTime expectedPickupAt;

    @Column(name = "picked_up_at")
    private OffsetDateTime pickedUpAt;

    @Column(name = "arrived_at")
    private OffsetDateTime arrivedAt;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;
}