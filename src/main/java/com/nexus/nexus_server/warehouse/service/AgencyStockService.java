package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.warehouse.entity.AgencyInventory;
import com.nexus.nexus_server.warehouse.entity.AgencyStockMovement;
import com.nexus.nexus_server.warehouse.enums.StockMovementType;
import com.nexus.nexus_server.warehouse.repository.AgencyInventoryRepository;
import com.nexus.nexus_server.warehouse.repository.AgencyStockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Changes an agency's stock. Every change updates agency_inventory and writes
 * one agency_stock_movement row, so the stock history always explains the current quantity.
 */
@Service
public class AgencyStockService {

    /** reference_type value for stock that came from a warehouse dispatch allocation. */
    public static final String REFERENCE_DISPATCH_ALLOCATION = "DISPATCH_ALLOCATION";

    private final AgencyInventoryRepository agencyInventoryRepository;
    private final AgencyStockMovementRepository agencyStockMovementRepository;

    public AgencyStockService(
            AgencyInventoryRepository agencyInventoryRepository,
            AgencyStockMovementRepository agencyStockMovementRepository
    ) {
        this.agencyInventoryRepository = agencyInventoryRepository;
        this.agencyStockMovementRepository = agencyStockMovementRepository;
    }

    /**
     * Adds received goods to the agency's stock and records a RECEIVED movement.
     * Creates the stock row the first time the agency receives this product.
     *
     * @return the new quantity on hand
     */
    @Transactional
    public int addStock(
            UUID agencyId,
            UUID productId,
            int quantity,
            String referenceType,
            UUID referenceId,
            UUID performedBy
    ) {
        if (quantity <= 0) {
            throw new BadRequestException("Quantity to add must be greater than zero");
        }

        AgencyInventory inventory = agencyInventoryRepository.findByAgencyIdAndProductId(agencyId, productId)
                .orElseGet(() -> newInventoryRow(agencyId, productId));

        inventory.setQuantityOnHand(inventory.getQuantityOnHand() + quantity);
        inventory.setUpdatedBy(performedBy);
        // Needed for a new row; for an existing row dirty checking would save it anyway
        agencyInventoryRepository.save(inventory);

        AgencyStockMovement movement = new AgencyStockMovement();
        movement.setAgencyId(agencyId);
        movement.setProductId(productId);
        movement.setMovementType(StockMovementType.RECEIVED);
        movement.setQuantity(quantity);
        movement.setReferenceType(referenceType);
        movement.setReferenceId(referenceId);
        movement.setPerformedBy(performedBy);
        agencyStockMovementRepository.save(movement);

        return inventory.getQuantityOnHand();
    }

    private AgencyInventory newInventoryRow(UUID agencyId, UUID productId) {
        AgencyInventory inventory = new AgencyInventory();
        inventory.setAgencyId(agencyId);
        inventory.setProductId(productId);
        inventory.setQuantityOnHand(0);
        inventory.setQuantityReserved(0);
        inventory.setReorderLevel(0);
        return inventory;
    }
}
