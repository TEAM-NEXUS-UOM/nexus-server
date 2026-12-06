package com.nexus.nexus_server.agent.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "operational_area")
@Getter
@Setter
public class OperationalArea {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "area_id", nullable = false)
    private UUID areaId;

    @Column(name = "agency_id", nullable = false)
    private UUID agencyId;

    @Column(name = "area_code", nullable = false, length = 20)
    private String areaCode;

    @Column(name = "area_name", nullable = false, length = 150)
    private String areaName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}