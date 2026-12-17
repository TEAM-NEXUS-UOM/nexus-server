package com.nexus.nexus_server.warehouse.entity;

import com.nexus.nexus_server.warehouse.enums.ReturnItemCondition;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;

@Entity
@Table(name = "outlet_return_item")
@Getter @Setter @NoArgsConstructor
public class OutletReturnItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "return_item_id", nullable = false)
    private UUID returnItemId;

    @Column(name = "return_id", nullable = false)
    private UUID returnId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_condition", nullable = false, length = 20)
    private ReturnItemCondition itemCondition;
}

