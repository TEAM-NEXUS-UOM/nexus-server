package com.nexus.nexus_server.warehouse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;
import java.time.OffsetDateTime;

@Entity
@Table(name = "agency_inventory")
@Getter
@Setter
@NoArgsConstructor
public class AgencyInventory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "inventory_id", nullable = false)
    private UUID inventoryId;

    @Column(name = "agency_id")
    private UUID agencyId;

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "quantity_on_hand")
    private Integer quantityOnHand;

    @Column(name = "quantity_reserved")
    private Integer quantityReserved;

    @Column(name = "reorder_level")
    private Integer reorderLevel;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

}
