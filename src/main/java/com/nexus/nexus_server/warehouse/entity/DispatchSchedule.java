package com.nexus.nexus_server.warehouse.entity;
import com.nexus.nexus_server.warehouse.enums.DispatchScheduleStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "dispatch_schedule")
@Getter
@Setter
@NoArgsConstructor
public class DispatchSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "schedule_id", nullable = false)
    private UUID scheduleId;

    @Column(name = "handover_id")
    private UUID handoverId;

    @Column(name = "warehouse_id")
    private UUID warehouseId;

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "supervisor_id")
    private UUID supervisorId;

    @Column(name = "status", length = 20)
    @Enumerated(EnumType.STRING)
    private DispatchScheduleStatus status;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}
