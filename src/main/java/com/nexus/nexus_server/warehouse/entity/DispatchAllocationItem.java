package com.nexus.nexus_server.warehouse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;

@Entity
@Table(name = "dispatch_allocation_item")
@Getter
@Setter
@NoArgsConstructor
public class DispatchAllocationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "allocation_item_id", nullable = false)
    private UUID allocationItemId;

    @Column(name = "dispatch_allocation_id")
    private UUID dispatchAllocationId;

    @Column(name = "order_item_id")
    private UUID orderItemId;

    @Column(name = "allocated_qty")
    private Integer allocatedQty;

    @Column(name = "loaded_qty")
    private Integer loadedQty;

    @Column(name = "received_qty")
    private Integer receivedQty;

}

