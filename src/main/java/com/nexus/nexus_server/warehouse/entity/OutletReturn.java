package com.nexus.nexus_server.warehouse.entity;

import com.nexus.nexus_server.warehouse.enums.OutletReturnStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "outlet_return")
@Getter @Setter @NoArgsConstructor
public class OutletReturn {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "return_id", nullable = false)
    private UUID returnId;

    @Column(name = "outlet_id", nullable = false)
    private UUID outletId;

    @Column(name = "recorded_by", nullable = false)
    private UUID recordedBy;

    @Column(name = "collected_stop_id")
    private UUID collectedStopId;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OutletReturnStatus status = OutletReturnStatus.REQUESTED;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "collected_at")
    private OffsetDateTime collectedAt;
}
