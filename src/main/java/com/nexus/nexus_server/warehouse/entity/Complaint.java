package com.nexus.nexus_server.warehouse.entity;
import com.nexus.nexus_server.warehouse.enums.ComplaintStatus;
import com.nexus.nexus_server.warehouse.enums.ComplaintType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;
import java.time.OffsetDateTime;

@Entity
@Table(name = "complaint")
@Getter
@Setter
@NoArgsConstructor
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "complaint_id", nullable = false)
    private UUID complaintId;

    @Column(name = "agency_id")
    private UUID agencyId;

    @Column(name = "outlet_id")
    private UUID outletId;

    @Column(name = "trip_id")
    private UUID tripId;

    @Column(name = "raised_by")
    private UUID raisedBy;

    @Column(name = "complaint_type", length = 30)
    @Enumerated(EnumType.STRING)
    private ComplaintType complaintType;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "status", length = 20)
    @Enumerated(EnumType.STRING)
    private ComplaintStatus status;

    @Column(name = "resolution_note", columnDefinition = "TEXT")
    private String resolutionNote;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;

}
