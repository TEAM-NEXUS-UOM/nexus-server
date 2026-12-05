package com.nexus.nexus_server.agent.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "retail_outlet")
public class RetailOutlet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "outlet_id")
    private UUID outletId;

    @Column(name = "area_id", nullable = false)
    private UUID areaId;

    @Column(name = "outlet_code", nullable = false, length = 20)
    private String outletCode;

    @Column(name = "outlet_name", nullable = false, length = 150)
    private String outletName;

    @Column(name = "owner_name", length = 150)
    private String ownerName;

    @Column(name = "contact_number", nullable = false, length = 20)
    private String contactNumber;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;   // DB default now()

    @Column(name = "updated_at", insertable = false, updatable = false)
    private OffsetDateTime updatedAt;   // DB default now()

    // getters and setters
}