package com.nexus.nexus_server.agency.entity;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "driver")

public class Driver {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "driver_id", nullable = false)
    private UUID driverId;

    @Column(name = "agency_id", nullable = false)
    private UUID agencyId;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "nic", nullable = false, length = 12, unique = true)
    private String nic;

    @Column(name = "contact_number", nullable = false, length = 20)
    private String contactNumber;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "licence_number", nullable = false, length = 20, unique = true)
    private String licenceNumber;

    @Column(name = "licence_expiry_date", nullable = false)
    private LocalDate licenceExpiryDate;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;
}
