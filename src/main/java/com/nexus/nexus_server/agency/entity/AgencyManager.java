
package com.nexus.nexus_server.agency.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "agency_manager")
@Getter
@Setter
public class AgencyManager {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "role", nullable = false, length = 30)
    private String role = "AGENCY_MANAGER";

    @Column(name = "agency_id", nullable = false)
    private UUID agencyId;
}
