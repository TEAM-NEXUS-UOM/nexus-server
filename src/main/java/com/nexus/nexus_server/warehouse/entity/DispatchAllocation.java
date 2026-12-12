package com.nexus.nexus_server.warehouse.entity;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;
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

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}
