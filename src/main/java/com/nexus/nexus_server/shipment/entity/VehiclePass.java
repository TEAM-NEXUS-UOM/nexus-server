package com.nexus.nexus_server.shipment.entity;

import com.nexus.nexus_server.shipment.enums.VehiclePassStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Gate pass for one agency lorry trip to the warehouse. Table: vehicle_pass.
 * Vehicle and driver come from the shipment trip; the pass adds the agent and the gate checks.
 */
@Entity
@Table(name = "vehicle_pass")
@Getter
@Setter
public class VehiclePass {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "pass_id", nullable = false)
    private UUID passId;

    // Readable number shown at the gate, e.g. VP-20261222-4F9A2C
    @Column(name = "pass_number", nullable = false, length = 30, unique = true)
    private String passNumber;

    // One pass per lorry trip (uq_vehicle_pass_trip)
    @Column(name = "shipment_trip_id", nullable = false, unique = true)
    private UUID shipmentTripId;

    // The agent travelling with the lorry
    @Column(name = "agent_id", nullable = false)
    private UUID agentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private VehiclePassStatus status = VehiclePassStatus.REQUESTED;

    // The pickup day the pass is valid for
    @Column(name = "valid_on", nullable = false)
    private LocalDate validOn;

    // Warehouse admin who issued the pass
    @Column(name = "issued_by")
    private UUID issuedBy;

    @Column(name = "issued_at")
    private OffsetDateTime issuedAt;

    // Warehouse supervisor who checked it at the gate
    @Column(name = "verified_by")
    private UUID verifiedBy;

    @Column(name = "verified_at")
    private OffsetDateTime verifiedAt;

    // Random, unguessable value encoded in the QR; never expose database IDs as the QR credential.
    @Column(name = "qr_token", unique = true, length = 64)
    private String qrToken;

    // Required when the pass is CANCELLED (ck_vehicle_pass_cancelled)
    @Column(name = "cancel_reason", columnDefinition = "TEXT")
    private String cancelReason;

    // Required when the Warehouse Admin rejects the agency-provided vehicle/driver details.
    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;
}
