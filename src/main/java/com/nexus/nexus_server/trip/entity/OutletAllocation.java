package com.nexus.nexus_server.trip.entity;

import com.nexus.nexus_server.trip.enums.OutletAllocationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * The goods planned for one shop on one trip stop. Table: outlet_allocation.
 */
@Entity
@Table(name = "outlet_allocation")
@Getter
@Setter
public class OutletAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "allocation_id", nullable = false)
    private UUID allocationId;

    @Column(name = "outlet_id", nullable = false)
    private UUID outletId;

    // Optional link to the shop's next order (agent module)
    @Column(name = "next_order_id")
    private UUID nextOrderId;

    // One allocation per stop (uq_outlet_allocation_stop)
    @Column(name = "trip_stop_id", unique = true)
    private UUID tripStopId;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OutletAllocationStatus status = OutletAllocationStatus.DRAFT;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;
}
