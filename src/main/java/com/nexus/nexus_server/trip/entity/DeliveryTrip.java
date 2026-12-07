package com.nexus.nexus_server.trip.entity;


import com.nexus.nexus_server.trip.enums.DeliveryTripStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity

@Table(name = "delivery_trip")
public class DeliveryTrip {

    @Id
    @GeneratedValue( strategy = GenerationType.UUID)
    @Column(name = "trip_id" , nullable = false)
    private UUID tripId;

    @Column(name = "agency_id" ,nullable = false)
    private UUID agencyId;

    @Column(name = "agent_id", nullable = false)
    private UUID agentId;

    @Column(name = "driver_id")
    private UUID driverId;

    @Column(name = "vehicle_id" , nullable = false)
    private UUID vehicleId;

    @Column(name = "scheduled_by" ,nullable = false)
    private UUID scheduledBy;

    @Column(name = "trip_date", nullable = false)
    private LocalDate tripDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status" , nullable = false , length = 20)
    private DeliveryTripStatus status = DeliveryTripStatus.PLANNED;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "ended_at ")
    private OffsetDateTime endedAt;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;


}
