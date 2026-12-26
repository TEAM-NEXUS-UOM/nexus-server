package com.nexus.nexus_server.trip.entity;

import com.nexus.nexus_server.trip.enums.DeliveryIssueStatus;
import com.nexus.nexus_server.trip.enums.DeliveryIssueType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "delivery_issue")
@Getter
@Setter
public class DeliveryIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "issue_id", nullable = false)
    private UUID issueId;

    @Column(name = "trip_id", nullable = false)
    private UUID tripId;

    @Column(name = "trip_stop_id")
    private UUID tripStopId;

    @Column(name = "reported_by", nullable = false)
    private UUID reportedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "issue_type", nullable = false, length = 30)
    private DeliveryIssueType issueType;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeliveryIssueStatus status = DeliveryIssueStatus.OPEN;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "reported_at", nullable = false)
    private OffsetDateTime reportedAt;

    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;
}
