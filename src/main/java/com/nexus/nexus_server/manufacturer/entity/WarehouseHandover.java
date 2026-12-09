
package com.nexus.nexus_server.manufacturer.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "warehouse_handover",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_warehouse_handover_reference",
                        columnNames = "handover_reference"
                ),
                @UniqueConstraint(
                        name = "uq_warehouse_handover_report",
                        columnNames = "report_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class WarehouseHandover {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "handover_id", nullable = false)
    private UUID handoverId;

    @Column(name = "handover_reference", nullable = false, length = 50)
    private String handoverReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", nullable = false, unique = true)
    private SapReport sapReport;

    // Warehouse receiving the handover
    @Column(name = "warehouse_id", nullable = false)
    private UUID warehouseId;

    // Manufacturing admin who hands over the stock
    @Column(name = "handed_over_by", nullable = false)
    private UUID handedOverBy;

    // Warehouse admin who receives the stock
    @Column(name = "received_by")
    private UUID receivedBy;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(name = "sent_at")
    private OffsetDateTime sentAt;

    @Column(name = "received_at")
    private OffsetDateTime receivedAt;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;
}
