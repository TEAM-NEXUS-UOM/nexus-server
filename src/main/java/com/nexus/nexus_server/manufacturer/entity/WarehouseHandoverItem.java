
package com.nexus.nexus_server.manufacturer.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "warehouse_handover_item",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_warehouse_handover_item_line",
                        columnNames = {"handover_id", "order_item_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class WarehouseHandoverItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "handover_item_id", nullable = false)
    private UUID handoverItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handover_id", nullable = false)
    private WarehouseHandover warehouseHandover;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", nullable = false)
    private AgencyOrderItem agencyOrderItem;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;
}
