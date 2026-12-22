
package com.nexus.nexus_server.agent.entity;

import com.nexus.nexus_server.auth.entity.AppUser;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "agent")
@Getter
@Setter
public class Agent {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "agency_id", nullable = false)
    private UUID agencyId;

    @Column(name = "employee_code", nullable = false, length = 20)
    private String employeeCode;
}
