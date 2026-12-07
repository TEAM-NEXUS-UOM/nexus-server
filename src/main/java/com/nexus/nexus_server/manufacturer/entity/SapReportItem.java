
package com.nexus.nexus_server.manufacturer.entity;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.product.entity.Product;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(
        name = "sap_report_item",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_sap_report_item_line",
                        columnNames = {"report_id", "agency_id", "product_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_sap_report_item_product",
                        columnList = "product_id"
                ),
                @Index(
                        name = "idx_sap_report_item_agency",
                        columnList = "agency_id"
                )
        }
)
@Getter
@Setter
public class SapReportItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "report_item_id", nullable = false, updatable = false)
    private UUID reportItemId;

    // Many report items belong to one SAP report
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", nullable = false)
    private SapReport sapReport;

    // Many report items can reference one product
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    // Many report items can reference one agency
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agency_id", nullable = false)
    private Agency agency;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(
            name = "due_payment",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal duePayment = BigDecimal.ZERO;
}
