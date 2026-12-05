
package com.nexus.nexus_server.agency.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "agency")
@Getter
@Setter
public class Agency {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "agency_id", nullable = false)
    private UUID agencyId;

    @Column(name = "agency_code", nullable = false, length = 20, unique = true)
    private String agencyCode;

    @Column(name = "agency_name", nullable = false, length = 150)
    private String agencyName;

    @Column(name = "email", length = 150, unique = true)
    private String email;

    @Column(name = "contact_number", nullable = false, length = 20)
    private String contactNumber;

    @Column(name = "address", nullable = false, columnDefinition = "TEXT")
    private String address;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "deactivated_at")
    private OffsetDateTime deactivatedAt;

    @Column(name = "deactivated_by")
    private UUID deactivatedBy;
}
