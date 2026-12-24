package com.nexus.nexus_server.trip.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * One product and quantity planned for a shop. Table: outlet_allocation_item.
 */
@Entity
@Table(name = "outlet_allocation_item")
@Getter
@Setter
public class OutletAllocationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "allocation_item_id", nullable = false)
    private UUID allocationItemId;

    @Column(name = "allocation_id", nullable = false)
    private UUID allocationId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "allocated_qty", nullable = false)
    private Integer allocatedQty;

    // Filled when the agent delivers (0 until then)
    @Column(name = "delivered_qty", nullable = false)
    private Integer deliveredQty = 0;
}
