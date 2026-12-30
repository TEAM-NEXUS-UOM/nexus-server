package com.nexus.nexus_server.warehouse.entity;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "dispatch_allocation")
@Getter
@Setter
@NoArgsConstructor
public class DispatchAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "dispatch_allocation_id", nullable = false)
    private UUID dispatchAllocationId;

    @Column(name = "schedule_id")
    private UUID scheduleId;

    @Column(name = "order_id")
    private UUID orderId;

    @Column(name = "agency_id")
    private UUID agencyId;

    @Column(name = "pickup_scheduled_at")
    private OffsetDateTime pickupScheduledAt;

    @Column(name = "loading_bay", length = 20)
    private String loadingBay;

    @Column(name = "status", length = 20)
    @Enumerated(EnumType.STRING)
    private DispatchAllocationStatus status;
    
    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "delivery_fee", precision = 12, scale = 2)
    private BigDecimal deliveryFee;

    @Column(name = "vehicle_arrived")
    private Boolean vehicleArrived;

    @Column(name = "parking_area", length = 100)
    private String parkingArea;

    @Column(name = "preparation_checks", columnDefinition = "TEXT")
    private String preparationChecks;

    @Column(name = "supervisor_pickup_checks", columnDefinition = "TEXT")
    private String supervisorPickupChecks;

    @Column(name = "review_status", length = 30)
    private String reviewStatus;

    @Column(name = "correction_reason", columnDefinition = "TEXT")
    private String correctionReason;

    @Column(name = "supervisor_reviewed_at")
    private OffsetDateTime supervisorReviewedAt;

    @Column(name = "dispatch_review_status", length = 30)
    private String dispatchReviewStatus;

    @Column(name = "dispatch_review_reason", columnDefinition = "TEXT")
    private String dispatchReviewReason;

    @Column(name = "vehicle_verified_at")
    private OffsetDateTime vehicleVerifiedAt;

    @Column(name = "vehicle_verified_by")
    private UUID vehicleVerifiedBy;

    @Column(name = "vehicle_verification_checks", columnDefinition = "TEXT")
    private String vehicleVerificationChecks;

    @Column(name = "dispatch_review_checks", columnDefinition = "TEXT")
    private String dispatchReviewChecks;

    @Column(name = "supervisor_review_checks", columnDefinition = "TEXT")
    private String supervisorReviewChecks;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}
