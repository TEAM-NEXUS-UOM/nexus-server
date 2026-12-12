package com.nexus.nexus_server.warehouse.entity;
import com.nexus.nexus_server.warehouse.enums.StockMovementType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;
import java.time.OffsetDateTime;

@Entity
@Table(name = "agency_stock_movement")
@Getter
@Setter
@NoArgsConstructor
public class AgencyStockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "movement_id", nullable = false)
    private UUID movementId;

    @Column(name = "agency_id")
    private UUID agencyId;

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "movement_type", length = 20)
    @Enumerated(EnumType.STRING)
     private StockMovementType movementType;
     
    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "reference_type", length = 30)
    private String referenceType;

    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(name = "performed_by")
    private UUID performedBy;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

}
