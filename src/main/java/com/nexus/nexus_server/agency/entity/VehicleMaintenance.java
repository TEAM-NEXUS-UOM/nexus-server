package com.nexus.nexus_server.agency.entity;

import com.nexus.nexus_server.agency.enums.MaintenanceType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter

@Table(name="vehicle_maintenance")
public class VehicleMaintenance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "maintenance_id", nullable = false)
    private UUID maintenanceId;

    @Column(name = "vehicle_id",nullable = false)
    private UUID vehicleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "maintenance_type" ,nullable = false,length = 30)
    private MaintenanceType maintenanceType;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name="service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(name="cost" , precision = 12, scale = 2)
    private BigDecimal cost;

    @Column(name="next_due_date")
    private LocalDate nextDueDate;

    @Column(name = "recorded_by", nullable = false)
    private UUID recordedBy;

    @Column(name = "created_at", nullable = false, insertable = false ,updatable = false)
    private OffsetDateTime createdAt;

}
