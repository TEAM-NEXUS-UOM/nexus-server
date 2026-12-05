package com.nexus.nexus_server.agent.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "operational_area")
public class OperationalArea {

    @Id
    @Column(name = "area_id", insertable = false, updatable = false)
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID areaId;

    @Column(name = "agency_id", nullable = false)
    private UUID agencyId;              // Sajan's table: plain UUID, no @ManyToOne

    @Column(name = "area_code", nullable = false, length = 20)
    private String areaCode;

    @Column(name = "area_name", nullable = false, length = 150)
    private String areaName;

    @Column(name = "description")
    private String description;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    // getters and setters (or Lombok @Getter/@Setter if the project uses it)
}