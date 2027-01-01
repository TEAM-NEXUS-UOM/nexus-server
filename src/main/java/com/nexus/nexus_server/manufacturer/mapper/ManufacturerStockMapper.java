package com.nexus.nexus_server.manufacturer.mapper;

import com.nexus.nexus_server.manufacturer.dto.response.ManufacturerStockResponse;
import com.nexus.nexus_server.manufacturer.dto.response.StockMovementResponse;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerInventory;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerStockMovement;

public final class ManufacturerStockMapper {

    private ManufacturerStockMapper() {
        // Utility class: only static methods, no instances
    }

    public static ManufacturerStockResponse toStockResponse(
            ManufacturerInventory inventory
    ) {
        int quantityOnHand = inventory.getQuantityOnHand();
        int quantityReserved = inventory.getQuantityReserved();
        int quantityAvailable = quantityOnHand - quantityReserved;

        return new ManufacturerStockResponse(
                inventory.getInventoryId(),
                inventory.getProduct().getProductId(),
                inventory.getProduct().getProductCode(),
                inventory.getProduct().getProductName(),
                inventory.getProduct().getUnitOfMeasure(),
                quantityOnHand,
                quantityReserved,
                quantityAvailable,
                inventory.getMinimumStockLevel(),
                quantityAvailable <= inventory.getMinimumStockLevel(),
                inventory.getUpdatedAt()
        );
    }

    public static StockMovementResponse toMovementResponse(
            ManufacturerStockMovement movement
    ) {
        return new StockMovementResponse(
                movement.getMovementId(),
                movement.getInventory().getProduct().getProductId(),
                movement.getInventory().getProduct().getProductCode(),
                movement.getInventory().getProduct().getProductName(),
                movement.getMovementType(),
                movement.getQuantity(),
                movement.getReferenceType(),
                movement.getReferenceId(),
                movement.getPerformedBy(),
                movement.getNote(),
                movement.getCreatedAt()
        );
    }
}

