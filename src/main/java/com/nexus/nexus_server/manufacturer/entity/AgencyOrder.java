
package com.nexus.nexus_server.manufacturer.entity;

import com.nexus.nexus_server.agency.entity.Agency;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "agency_order",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_agency_order_report_agency",
                        columnNames = {"report_id", "agency_id"}
                ),
                @UniqueConstraint(
                        name = "uq_agency_order_id_agency",
                        columnNames = {"order_id", "agency_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class AgencyOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", nullable = false)
    private SapReport sapReport;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agency_id", nullable = false)
    private Agency agency;

    // Manufacturing admin who created the order
    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;
}
