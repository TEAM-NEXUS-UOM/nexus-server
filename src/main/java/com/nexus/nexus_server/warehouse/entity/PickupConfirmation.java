package com.nexus.nexus_server.warehouse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;
import java.time.OffsetDateTime;

@Entity
@Table(name = "pickup_confirmation")
@Getter
@Setter
@NoArgsConstructor
public class PickupConfirmation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "pickup_confirmation_id", nullable = false)
    private UUID pickupConfirmationId;

    @Column(name = "shipment_trip_id")
    private UUID shipmentTripId;

    @Column(name = "confirmed_by")
    private UUID confirmedBy;

    @Column(name = "confirmed_at", insertable = false, updatable = false)
    private OffsetDateTime confirmedAt;

    @Column(name = "signature_url", columnDefinition = "TEXT")
    private String signatureUrl;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

}

