
package com.nexus.nexus_server.warehouse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "warehouse_supervisor")
@Getter
@Setter
public class WarehouseSupervisor {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "role", nullable = false, length = 30)
    private String role = "WAREHOUSE_SUPERVISOR";

    @Column(name = "warehouse_id", nullable = false)
    private UUID warehouseId;
}
