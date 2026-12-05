package com.nexus.nexus_server.manufacturer.entity;

import com.nexus.nexus_server.common.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "manufacturing_admin")
@Getter
@Setter
public class ManufacturingAdmin {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private Role role = Role.MANUFACTURING_ADMIN;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;
}