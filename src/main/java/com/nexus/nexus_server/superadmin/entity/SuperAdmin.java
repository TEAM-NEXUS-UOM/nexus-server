package com.nexus.nexus_server.superadmin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "super_admin")
@Getter
@Setter
public class SuperAdmin {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "role", nullable = false, insertable = false, updatable = false)
    private String role;
}