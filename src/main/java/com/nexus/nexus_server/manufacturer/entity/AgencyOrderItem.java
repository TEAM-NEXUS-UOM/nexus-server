
package com.nexus.nexus_server.manufacturer.entity;

import com.nexus.nexus_server.product.entity.Product;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "agency_order_item",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_agency_order_item_product",
                        columnNames = {"order_id", "product_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class AgencyOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "order_item_id", nullable = false)
    private UUID orderItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private AgencyOrder agencyOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "requested_qty", nullable = false)
    private Integer requestedQty;

    @Column(name = "allocated_qty", nullable = false)
    private Integer allocatedQty = 0;

    @Column(name = "manufacturer_allocation_status", nullable = false, length = 20)
    private String manufacturerAllocationStatus = "PENDING";

    @Column(name = "manufacturer_allocated_qty", nullable = false)
    private Integer manufacturerAllocatedQty = 0;
}
