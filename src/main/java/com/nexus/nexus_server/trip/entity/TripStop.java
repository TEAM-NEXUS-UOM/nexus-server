package com.nexus.nexus_server.trip.entity;

import com.nexus.nexus_server.trip.enums.TripStopStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity

@Table(name = "trip_stop")
public class TripStop {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "trip_stop_id", nullable = false)
    private UUID tripStopId;

    @Column(name = "trip_id", nullable = false)
    private UUID tripId;

    @Column(name = "outlet_id", nullable = false)
    private UUID outletId;

    @Column(name = "stop_sequence", nullable = false)
    private Integer stopSequence;

    @Column(name = "planned_arrival_at")
    private OffsetDateTime plannedArrivalAt;

    @Column(name = "actual_arrival_at")
    private OffsetDateTime actualArrivalAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TripStopStatus status = TripStopStatus.PENDING;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

}
